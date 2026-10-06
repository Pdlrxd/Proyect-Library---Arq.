/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.db;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.BaseDataType;
import com.j256.ormlite.support.DatabaseResults;

import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Persister to store LocalDate as a String in the database.
 */
public class LocalDatePersister extends BaseDataType {

    /**
     * Singleton instance.
     */
    private static final LocalDatePersister INSTANCE = new LocalDatePersister();

    /**
     * Private constructor.
     */
    private LocalDatePersister() {
        super(SqlType.STRING, new Class<?>[]{LocalDate.class});
    }

    /**
     * Gets the singleton instance of this persister.
     *
     * @return the singleton instance
     */
    public static LocalDatePersister getSingleton() {
        return INSTANCE;
    }

    /**
     * Parses the default string.
     *
     * @param fieldType the field type
     * @param defaultStr the default string
     * @return the parsed object
     */
    @Override
    public Object parseDefaultString(FieldType fieldType, String defaultStr) {
        return defaultStr;
    }

    /**
     * Converts a database result to a SQL argument.
     *
     * @param fieldType the field type
     * @param results the database results
     * @param columnPos the column position
     * @return the SQL argument as a String
     * @throws SQLException if a database error occurs
     */
    @Override
    public Object resultToSqlArg(FieldType fieldType, DatabaseResults results, int columnPos) throws SQLException {
        return results.getString(columnPos);
    }

    /**
     * Converts a SQL argument to a Java object.
     *
     * @param fieldType the field type
     * @param sqlArg the SQL argument (String)
     * @param columnPos the column position
     * @return the Java object as LocalDate
     */
    @Override
    public Object sqlArgToJava(FieldType fieldType, Object sqlArg, int columnPos) {
        if (sqlArg == null) {
            return null;
        }
        return LocalDate.parse((String) sqlArg);
    }

    /**
     * Converts a Java object to a SQL argument.
     *
     * @param fieldType the field type
     * @param javaObject the Java object (LocalDate)
     * @return the SQL argument as String
     */
    @Override
    public Object javaToSqlArg(FieldType fieldType, Object javaObject) {
        if (javaObject == null) {
            return null;
        }
        return javaObject.toString();
    }
}