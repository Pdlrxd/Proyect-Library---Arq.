/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Base Data Access Object providing shared CRUD operations and transaction support.
 *
 * @param <T> the entity type
 */
public abstract class BaseDao<T> {

    /**
     * The ORMLite Dao instance.
     */
    protected final Dao<T, Integer> dao;

    /**
     * Constructs a new BaseDao.
     *
     * @param connectionSource the database connection source
     * @param clazz            the entity class
     */
    public BaseDao(ConnectionSource connectionSource, Class<T> clazz) {
        try {
            this.dao = DaoManager.createDao(connectionSource, clazz);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create DAO for " + clazz.getSimpleName(), e);
        }
    }

    /**
     * Finds all entities.
     *
     * @return a list of all entities
     */
    public List<T> findAll() {
        try {
            return dao.queryForAll();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all entities", e);
        }
    }

    /**
     * Finds an entity by its ID.
     *
     * @param id the entity ID
     * @return the entity, or null if not found
     */
    public T findById(int id) {
        try {
            return dao.queryForId(id);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find entity by ID: " + id, e);
        }
    }

    /**
     * Creates a new entity in the database.
     *
     * @param entity the entity to create
     */
    public void create(T entity) {
        try {
            dao.create(entity);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create entity", e);
        }
    }

    /**
     * Updates an existing entity in the database.
     *
     * @param entity the entity to update
     */
    public void update(T entity) {
        try {
            dao.update(entity);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update entity", e);
        }
    }

    /**
     * Deletes an entity from the database.
     *
     * @param entity the entity to delete
     */
    public void delete(T entity) {
        try {
            dao.delete(entity);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete entity", e);
        }
    }

    /**
     * Executes a block of code within a database transaction.
     *
     * @param callable the block of code to execute
     * @param <R>      the return type
     * @return the result of the callable
     * @throws SQLException if a database error occurs during the transaction
     */
    public <R> R transaction(Callable<R> callable) throws SQLException {
        try {
            return TransactionManager.callInTransaction(dao.getConnectionSource(), callable);
        } catch (SQLException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }
}