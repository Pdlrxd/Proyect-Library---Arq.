/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Page;

import java.util.List;

/**
 * Service class for managing books in the library catalog.
 */
public final class BookService {

    /**
     * Default zero-based page index.
     */
    public static final int DEFAULT_PAGE = 0;

    /**
     * Default number of books per page.
     */
    public static final int DEFAULT_SIZE = 20;

    /**
     * Maximum allowed number of books per page.
     */
    public static final int MAX_SIZE = 100;

    /**
     * The data access object for books.
     */
    private final BookDao dao;

    /**
     * Constructs a new BookService.
     *
     * @param dao the BookDao to use for database operations
     */
    public BookService(BookDao dao) {
        this.dao = dao;
    }

    /**
     * Lists all books in the catalog.
     *
     * @return a list of all books
     */
    public List<Book> listAll() {
        return dao.findAll();
    }

    /**
     * Lists a paginated slice of books ordered by ID ascending.
     *
     * @param page the zero-based page index (must be >= 0)
     * @param size the page size (must be between 1 and {@value #MAX_SIZE})
     * @return a page containing the requested books and pagination metadata
     * @throws IllegalArgumentException if page or size is out of bounds
     */
    public Page<Book> listPage(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_SIZE);
        }
        long offset = (long) page * size;
        List<Book> items = dao.findPage(offset, size);
        long total = dao.count();
        return new Page<>(items, page, size, total);
    }

    /**
     * Finds a book by its ID.
     *
     * @param id the ID of the book
     * @return the book, or null if not found
     */
    public Book findById(int id) {
        return dao.findById(id);
    }

    /**
     * Creates a new book in the catalog and initializes its available copies.
     *
     * @param book the book to create
     * @return the created book
     */
    public Book create(Book book) {
        book.setAvailableCopies(book.getTotalCopies());
        dao.create(book);
        return book;
    }

    /**
     * Borrows a copy of a book, decreasing its available copies by one.
     *
     * @param bookId the ID of the book to borrow
     * @return the borrowed book
     * @throws NotFoundException     if the book is not found
     * @throws IllegalStateException if there are no available copies
     */
    public Book borrow(int bookId) {
        Book book = dao.findById(bookId);
        if (book == null) {
            throw new NotFoundException("Book not found: " + bookId);
        }
        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("No available copies of book " + bookId);
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        dao.update(book);
        return book;
    }

    /**
     * Returns a copy of a book, increasing its available copies by one.
     *
     * @param bookId the ID of the book to return
     * @return the updated book
     * @throws NotFoundException if the book is not found
     */
    public Book returnCopy(int bookId) {
        Book book = dao.findById(bookId);
        if (book == null) {
            throw new NotFoundException("Book not found: " + bookId);
        }
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        dao.update(book);
        return book;
    }
}