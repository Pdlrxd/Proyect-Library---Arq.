/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import cl.ucn.disc.arqsist.library.model.Book;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;

/**
 * Data Access Object for the Book entity.
 */
public final class BookDao extends BaseDao<Book> {

    /**
     * Constructs a new BookDao.
     *
     * @param connectionSource the database connection source
     */
    public BookDao(ConnectionSource connectionSource) {
        super(connectionSource, Book.class);
    }

    /**
     * Finds a single page of books ordered deterministically by ID.
     *
     * @param offset the zero-based row offset
     * @param limit  the maximum number of rows to return
     * @return the list of books in the requested page
     */
    public List<Book> findPage(long offset, long limit) {
        try {
            return dao.queryBuilder()
                    .orderBy("id", true)
                    .offset(offset)
                    .limit(limit)
                    .query();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch page of books", e);
        }
    }

    /**
     * Counts the total number of books in the catalog.
     *
     * @return total book count
     */
    public long count() {
        try {
            return dao.countOf();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count books", e);
        }
    }
}