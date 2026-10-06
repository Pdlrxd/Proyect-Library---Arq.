/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Service class for managing book loans.
 */
public final class LoanService {

    public static final int DUE_DAYS = 21;

    private final LoanDao loanDao;
    private final BookDao bookDao;

    /**
     * Constructs a new LoanService.
     *
     * @param loanDao the loan data access object
     * @param bookDao the book data access object
     */
    public LoanService(LoanDao loanDao, BookDao bookDao) {
        this.loanDao = loanDao;
        this.bookDao = bookDao;
    }

    /**
     * Finds all loans.
     *
     * @return a list of all loans
     */
    public List<Loan> findAll() {
        return loanDao.findAll();
    }

    /**
     * Returns a borrowed book and computes any overdue fees.
     *
     * @param loanId the ID of the loan
     * @return the updated loan
     */
    public Loan returnLoan(int loanId) {
        Loan loan = loanDao.findById(loanId);
        if (loan == null || loan.isReturned()) {
            return loan;
        }

        loan.setReturned(true);
        LocalDate today = LocalDate.now();
        loan.setReturnDate(today);

        LocalDate due = loan.getDueDate();
        if (today.isAfter(due)) {
            long daysOverdue = ChronoUnit.DAYS.between(due, today);
            loan.setOverdueFee(daysOverdue * 1.0);
        }

        loanDao.update(loan);

        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookDao.update(book);

        return loan;
    }

    /**
     * Finds all currently overdue loans.
     *
     * @return a list of overdue loans
     */
    public List<Loan> overdueLoans() {
        LocalDate today = LocalDate.now();
        return loanDao.findAll().stream()
                .filter(l -> !l.isReturned() && l.getDueDate().isBefore(today))
                .toList();
    }
}