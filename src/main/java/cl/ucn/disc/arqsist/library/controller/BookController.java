/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.controller;

import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.service.BookService;
import io.javalin.config.JavalinConfig;

/**
 * Controller for book operations.
 */
public final class BookController {

    private final BookService service;

    /**
     * Constructs a new BookController.
     *
     * @param service the book service
     */
    public BookController(BookService service) {
        this.service = service;
    }

    /**
     * Registers the book routes in Javalin.
     *
     * @param config the Javalin configuration
     */
    public void register(JavalinConfig config) {
        config.routes.get("/books", ctx -> {
            int page = parseIntParam(ctx.queryParam("page"), BookService.DEFAULT_PAGE, "page");
            int size = parseIntParam(ctx.queryParam("size"), BookService.DEFAULT_SIZE, "size");
            ctx.json(service.listPage(page, size));
        });
        config.routes.get("/books/{id}", ctx -> ctx.json(service.findById(Integer.parseInt(ctx.pathParam("id")))));
        config.routes.post("/books", ctx -> ctx.json(service.create(ctx.bodyAsClass(Book.class))));
    }

    private static int parseIntParam(String raw, int defaultValue, String name) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
    }
}