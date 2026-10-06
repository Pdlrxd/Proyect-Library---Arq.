/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import cl.ucn.disc.arqsist.library.model.Loan;
import com.j256.ormlite.support.ConnectionSource;

/**
 * Data Access Object for the Loan entity.
 */
public final class LoanDao extends BaseDao<Loan> {

    /**
     * Constructs a new LoanDao.
     *
     * @param connectionSource the database connection source
     */
    public LoanDao(ConnectionSource connectionSource) {
        super(connectionSource, Loan.class);
    }
}