/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import cl.ucn.disc.arqsist.library.model.Reservation;
import com.j256.ormlite.support.ConnectionSource;

/**
 * Data Access Object for the Reservation entity.
 */
public final class ReservationDao extends BaseDao<Reservation> {

    /**
     * Constructs a new ReservationDao.
     *
     * @param connectionSource the database connection source
     */
    public ReservationDao(ConnectionSource connectionSource) {
        super(connectionSource, Reservation.class);
    }
}