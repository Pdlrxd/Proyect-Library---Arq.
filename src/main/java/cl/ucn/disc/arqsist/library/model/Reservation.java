/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.model;

import cl.ucn.disc.arqsist.library.db.LocalDatePersister;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Represents a book reservation made by a member.
 */
@DatabaseTable(tableName = "reservations")
public final class Reservation {

    /**
     * The unique identifier of the reservation.
     */
    @DatabaseField(generatedId = true)
    private int id;

    /**
     * The member who reserved the book.
     */
    @DatabaseField(canBeNull = false, foreign = true, foreignAutoRefresh = true)
    private Member member;

    /**
     * The reserved book.
     */
    @DatabaseField(canBeNull = false, foreign = true, foreignAutoRefresh = true)
    private Book book;

    /**
     * The date the reservation was made.
     */
    @DatabaseField(canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate reservedAt;

    /**
     * True if the reservation has been fulfilled, false otherwise.
     */
    @DatabaseField
    private boolean fulfilled;

    /**
     * Default constructor for ORMLite.
     */
    public Reservation() {
    }

    /**
     * Creates a new Reservation.
     *
     * @param member     the member making the reservation
     * @param book       the book being reserved
     * @param reservedAt the date the reservation was created
     */
    public Reservation(Member member, Book book, LocalDate reservedAt) {
        this.member = member;
        this.book = book;
        this.reservedAt = reservedAt;
        this.fulfilled = false;
    }

    /**
     * Gets the reservation ID.
     *
     * @return the reservation ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the reservation ID.
     *
     * @param id the reservation ID to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets the member.
     *
     * @return the member
     */
    public Member getMember() {
        return member;
    }

    /**
     * Sets the member.
     *
     * @param member the member to set
     */
    public void setMember(Member member) {
        this.member = member;
    }

    /**
     * Gets the book.
     *
     * @return the book
     */
    public Book getBook() {
        return book;
    }

    /**
     * Sets the book.
     *
     * @param book the book to set
     */
    public void setBook(Book book) {
        this.book = book;
    }

    /**
     * Gets the reservation date.
     *
     * @return the reservation date
     */
    public LocalDate getReservedAt() {
        return reservedAt;
    }

    /**
     * Sets the reservation date.
     *
     * @param reservedAt the reservation date to set
     */
    public void setReservedAt(LocalDate reservedAt) {
        this.reservedAt = reservedAt;
    }

    /**
     * Checks if the reservation is fulfilled.
     *
     * @return true if fulfilled, false otherwise
     */
    public boolean isFulfilled() {
        return fulfilled;
    }

    /**
     * Sets the fulfilled status.
     *
     * @param fulfilled the fulfilled status to set
     */
    public void setFulfilled(boolean fulfilled) {
        this.fulfilled = fulfilled;
    }
}