/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.controller.BookController;
import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Page;
import cl.ucn.disc.arqsist.library.service.BookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests pagination behavior for {@code GET /books} and {@link BookService#listPage(int, int)}.
 */
final class BookPaginationTest {

    private static final int TOTAL_BOOKS = 55;

    @Test
    void listPageCoversDefaultsSlicesAndBounds() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");
        BookService service = new BookService(new BookDao(db.connectionSource()));
        seedBooks(service, TOTAL_BOOKS);

        // Default page (page=0, size=20)
        Page<Book> first = service.listPage(BookService.DEFAULT_PAGE, BookService.DEFAULT_SIZE);
        assertEquals(20, first.items().size());
        assertEquals(0, first.page());
        assertEquals(20, first.size());
        assertEquals(TOTAL_BOOKS, first.total());
        assertEquals(1, first.items().getFirst().getId());
        assertEquals(20, first.items().getLast().getId());

        // Second page has distinct ordered items (21..40)
        Page<Book> second = service.listPage(1, 20);
        assertEquals(20, second.items().size());
        assertEquals(21, second.items().getFirst().getId());
        assertEquals(40, second.items().getLast().getId());

        // Last partial page (41..55 -> 15 items)
        Page<Book> last = service.listPage(2, 20);
        assertEquals(15, last.items().size());
        assertEquals(41, last.items().getFirst().getId());
        assertEquals(55, last.items().getLast().getId());

        // No duplicate IDs across all pages
        Set<Integer> seenIds = new HashSet<>();
        first.items().forEach(b -> seenIds.add(b.getId()));
        second.items().forEach(b -> seenIds.add(b.getId()));
        last.items().forEach(b -> seenIds.add(b.getId()));
        assertEquals(TOTAL_BOOKS, seenIds.size());

        // Out-of-range page returns empty list with accurate total
        Page<Book> empty = service.listPage(10, 20);
        assertTrue(empty.items().isEmpty());
        assertEquals(TOTAL_BOOKS, empty.total());

        // Invalid parameters throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> service.listPage(-1, 20));
        assertThrows(IllegalArgumentException.class, () -> service.listPage(0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.listPage(0, BookService.MAX_SIZE + 1));
    }

    @Test
    void getBooksHttpEndpointPaginatesAndValidatesQueryParams() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");
        BookService service = new BookService(new BookDao(db.connectionSource()));
        seedBooks(service, TOTAL_BOOKS);

        BookController controller = new BookController(service);
        Javalin app = Javalin.create(config -> {
            controller.register(config);
            config.routes.exception(IllegalArgumentException.class,
                    (e, ctx) -> ctx.status(400).json(Map.of("error", e.getMessage())));
        });
        app.start(0);

        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();
        String baseUrl = "http://localhost:" + app.port();

        try {
            // Default GET /books returns 20 items and metadata
            HttpResponse<String> defaultResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/books")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, defaultResp.statusCode());
            JsonNode defaultJson = mapper.readTree(defaultResp.body());
            assertEquals(20, defaultJson.get("items").size());
            assertEquals(0, defaultJson.get("page").asInt());
            assertEquals(20, defaultJson.get("size").asInt());
            assertEquals(TOTAL_BOOKS, defaultJson.get("total").asLong());

            // Explicit page=2&size=15 returns 15 items starting at id 31
            HttpResponse<String> sliceResp = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/books?page=2&size=15")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, sliceResp.statusCode());
            JsonNode sliceJson = mapper.readTree(sliceResp.body());
            assertEquals(15, sliceJson.get("items").size());
            assertEquals(31, sliceJson.get("items").get(0).get("id").asInt());

            // Invalid query params return HTTP 400
            for (String query : new String[]{"?page=-1", "?size=0", "?size=101", "?page=abc"}) {
                HttpResponse<String> badResp = client.send(
                        HttpRequest.newBuilder(URI.create(baseUrl + "/books" + query)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(400, badResp.statusCode(), "Expected 400 for query " + query);
            }
        } finally {
            app.stop();
        }
    }

    private static void seedBooks(BookService service, int count) {
        for (int i = 1; i <= count; i++) {
            service.create(new Book("Book " + i, "Author " + i, "ISBN-" + i, 5));
        }
    }
}