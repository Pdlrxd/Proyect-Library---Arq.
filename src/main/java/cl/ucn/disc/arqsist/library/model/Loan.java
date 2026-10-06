/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.model;

import cl.ucn.disc.arqsist.library.db.LocalDatePersister;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Represents a library loan.
 */
@DatabaseTable(tableName = "loans")
public final class Loan {

    /**
     * The unique identifier of the loan.
     */
    @DatabaseField(generatedId = true)
    private int id;

    /**
     * The member who borrowed the book.
     */
    @DatabaseField(canBeNull = false, foreign = true, foreignAutoRefresh = true)
    private Member member;

    /**
     * The borrowed book.
     */
    @DatabaseField(canBeNull = false, foreign = true, foreignAutoRefresh = true)
    private Book book;

    /**
     * The date the loan was created.
     */
    @DatabaseField(canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate loanDate;

    /**
     * The date the loan is due.
     */
    @DatabaseField(canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dueDate;

    /**
     * The date the book was returned.
     */
    @DatabaseField(persisterClass = LocalDatePersister.class)
    private LocalDate returnDate;

    /**
     * True if the book has been returned, false otherwise.
     */
    @DatabaseField
    private boolean returned;

    /**
     * The accumulated fee for overdue return.
     */
    @DatabaseField
    private double overdueFee;

    /**
     * Default constructor for ORMLite.
     */
    public Loan() {
    }

    /**
     * Creates a new Loan.
     *
     * @param member   the member borrowing the book
     * @param book     the book being borrowed
     * @param loanDate the date the loan was created
     * @param dueDate  the date the loan is due
     */
    public Loan(Member member, Book book, LocalDate loanDate, LocalDate dueDate) {
        this.member = member;
        this.book = book;
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.returned = false;
        this.overdueFee = 0.0;
    }

    /**
     * Gets the loan ID.
     *
     * @return the loan ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the loan ID.
     *
     * @param id the loan ID to set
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
     * Gets the loan date.
     *
     * @return the loan date
     */
    public LocalDate getLoanDate() {
        return loanDate;
    }

    /**
     * Sets the loan date.
     *
     * @param loanDate the loan date to set
     */
    public void setLoanDate(LocalDate loanDate) {
        this.loanDate = loanDate;
    }

    /**
     * Gets the due date.
     *
     * @return the due date
     */
    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * Sets the due date.
     *
     * @param dueDate the due date to set
     */
    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    /**
     * Gets the return date.
     *
     * @return the return date
     */
    public LocalDate getReturnDate() {
        return returnDate;
    }

    /**
     * Sets the return date.
     *
     * @param returnDate the return date to set
     */
    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    /**
     * Checks if the loan is returned.
     *
     * @return true if returned, false otherwise
     */
    public boolean isReturned() {
        return returned;
    }

    /**
     * Sets the returned status.
     *
     * @param returned the returned status to set
     */
    public void setReturned(boolean returned) {
        this.returned = returned;
    }

    /**
     * Gets the overdue fee.
     *
     * @return the overdue fee
     */
    public double getOverdueFee() {
        return overdueFee;
    }

    /**
     * Sets the overdue fee.
     *
     * @param overdueFee the overdue fee to set
     */
    public void setOverdueFee(double overdueFee) {
        this.overdueFee = overdueFee;
    }
}