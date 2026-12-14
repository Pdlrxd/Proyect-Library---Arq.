/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.controller.BookController;
import cl.ucn.disc.arqsist.library.controller.LoanController;
import cl.ucn.disc.arqsist.library.controller.MemberController;
import cl.ucn.disc.arqsist.library.controller.ReservationController;
import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.dao.ReservationDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.service.BookService;
import cl.ucn.disc.arqsist.library.service.LoanService;
import cl.ucn.disc.arqsist.library.service.MemberService;
import cl.ucn.disc.arqsist.library.service.ReservationService;
import cl.ucn.disc.arqsist.library.service.NotFoundException;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Map;

import cl.ucn.disc.arqsist.library.grpc.MemberGrpcService;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

public final class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);

    /**
     * The time to wait for a server to stop, in seconds.
     */
    private static final long STOP_TIMEOUT_SECONDS = 5;

    public static void main(String[] args) throws Exception {
        String dbPath = env("DB_PATH", "database.db");
        String grpcBindHost = env("GRPC_BIND_HOST", MemberGrpcService.HOST);
        log.info("Configuration: DB_PATH={}, GRPC_BIND_HOST={}", dbPath, grpcBindHost);

        log.info("Starting database connection");
        String jdbcUrl = "jdbc:sqlite:" + dbPath;
        Database db = new Database(jdbcUrl);

        log.info("Seeding database if empty");
        db.seedIfEmpty();

        log.info("Initializing DAOs");
        BookDao bookDao = new BookDao(db.connectionSource());
        MemberDao memberDao = new MemberDao(db.connectionSource());
        LoanDao loanDao = new LoanDao(db.connectionSource());
        ReservationDao reservationDao = new ReservationDao(db.connectionSource());

        log.info("Initializing Clock (America/Santiago)");
        Clock clock = Clock.system(ZoneId.of("America/Santiago"));

        log.info("Initializing Services");
        BookService bookService = new BookService(bookDao);
        MemberService memberService = new MemberService(memberDao);
        LoanService loanService = new LoanService(loanDao, memberDao, bookService, clock);
        ReservationService reservationService = new ReservationService(reservationDao, memberDao, loanDao, bookService,
                clock);

        log.info("starting the member gRPC server on {}:{}", grpcBindHost, MemberGrpcService.PORT);
        Server memberServer = NettyServerBuilder
                .forAddress(new InetSocketAddress(grpcBindHost, MemberGrpcService.PORT))
                .addService(new MemberGrpcService(memberService))
                .build()
                .start();

        // Register the hook now: a later start failure must not leave the server
        // running.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("stopping the gRPC server");
            stop(memberServer);
        }));

        log.info("Initializing Controllers");
        BookController bookController = new BookController(bookService);
        MemberController memberController = new MemberController(memberService);
        LoanController loanController = new LoanController(loanService);
        ReservationController reservationController = new ReservationController(reservationService);

        log.info("Configuring Javalin server");
        Javalin app = Javalin.create(config -> {
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "/public";
                staticFiles.location = Location.CLASSPATH;
            });

            config.jsonMapper(new JavalinJackson()
                    .updateMapper(mapper -> mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)));

            bookController.register(config);
            memberController.register(config);
            loanController.register(config);
            reservationController.register(config);

            log.info("Registering Exception Handlers");
            config.routes.exception(NotFoundException.class,
                    (e, ctx) -> ctx.status(404).json(Map.of("error", e.getMessage())));
            config.routes.exception(IllegalArgumentException.class,
                    (e, ctx) -> ctx.status(400).json(Map.of("error", e.getMessage())));
            config.routes.exception(IllegalStateException.class,
                    (e, ctx) -> ctx.status(409).json(Map.of("error", e.getMessage())));
        });

        log.info("Starting server on port 7070");
        app.start(7070);
        log.info("the web server is ready");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("stopping the web server");
            app.stop();
        }));
    }

    /**
     * Read an environment variable or return the default when unset or blank.
     *
     * @param name         the variable name
     * @param defaultValue the fallback value
     * @return the effective value
     */
    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    /**
     * Stop a gRPC server and wait for the running calls to end.
     *
     * @param server the server to stop
     */
    private static void stop(Server server) {
        // shutdown refuses new calls and lets the running calls end.
        server.shutdown();
        try {
            if (!server.awaitTermination(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                // The calls did not end in time: cancel them.
                server.shutdownNow();
            }
        } catch (InterruptedException e) {
            server.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

}