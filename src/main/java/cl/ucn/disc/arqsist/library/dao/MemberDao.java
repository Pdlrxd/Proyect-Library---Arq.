/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import cl.ucn.disc.arqsist.library.model.Member;
import com.j256.ormlite.support.ConnectionSource;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.SelectArg;
import java.sql.SQLException;
import java.util.List;
import com.j256.ormlite.field.SqlType;

/**
 * Data Access Object for the Member entity.
 */
public final class MemberDao extends BaseDao<Member> {

    /**
     * Constructs a new MemberDao.
     *
     * @param connectionSource the database connection source
     */
    public MemberDao(ConnectionSource connectionSource) {
        super(connectionSource, Member.class);
    }

    /**
     * Searches members whose name contains the given literal substring (ASCII case-insensitive),
     * ordered by ID ascending.
     *
     * @param query the literal text to search for
     * @return the matching members
     */
    public List<Member> searchByName(String query) {
        try {
            QueryBuilder<Member, Integer> qb = dao.queryBuilder();
            qb.orderBy("id", true);
            qb.where().raw("instr(lower(name), lower(?)) > 0", new SelectArg(SqlType.STRING, query));
            return qb.query();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search members by name", e);
        }
    }
}