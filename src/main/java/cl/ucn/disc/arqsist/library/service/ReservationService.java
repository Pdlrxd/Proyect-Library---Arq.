/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.dao.ReservationDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.model.Reservation;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class for managing book reservations.
 */
public final class ReservationService {

    private final ReservationDao reservationDao;
    private final BookDao bookDao;
    private final MemberDao memberDao;
    private final LoanDao loanDao;

    /**
     * Constructs a new ReservationService.
     *
     * @param reservationDao the reservation data access object
     * @param bookDao        the book data access object
     * @param memberDao      the member data access object
     * @param loanDao        the loan data access object
     */
    public ReservationService(ReservationDao reservationDao, BookDao bookDao, MemberDao memberDao, LoanDao loanDao) {
        this.reservationDao = reservationDao;
        this.bookDao = bookDao;
        this.memberDao = memberDao;
        this.loanDao = loanDao;
    }

    /**
     * Reserves a book for a member.
     *
     * @param bookId   the ID of the book
     * @param memberId the ID of the member
     * @return the created reservation
     */
    public Reservation reserve(int bookId, int memberId) {
        Book book = bookDao.findById(bookId);
        Member member = memberDao.findById(memberId);
        Reservation reservation = new Reservation(member, book, LocalDate.now());
        reservationDao.create(reservation);
        return reservation;
    }

    /**
     * Finds all reservations.
     *
     * @return a list of all reservations
     */
    public List<Reservation> findAll() {
        return reservationDao.findAll();
    }

    /**
     * Fulfills a reservation by creating a loan for the reserved book.
     *
     * @param reservationId the ID of the reservation
     * @return the created loan
     * @throws IllegalStateException if the reservation is not available
     */
    public Loan fulfill(int reservationId) {
        Reservation reservation = reservationDao.findById(reservationId);
        if (reservation == null || reservation.isFulfilled()) {
            throw new IllegalStateException("Reservation not available");
        }

        reservation.setFulfilled(true);
        reservationDao.update(reservation);

        LocalDate today = LocalDate.now();
        LocalDate dueDate = LoanPolicy.dueDate(today);
        Loan loan = new Loan(reservation.getMember(), reservation.getBook(), today, dueDate);
        loanDao.create(loan);
        return loan;
    }
}