/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.dao.ReservationDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.model.Reservation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Service class for managing book reservations.
 */
public final class ReservationService {

    private final ReservationDao reservationDao;
    private final MemberDao memberDao;
    private final LoanDao loanDao;
    private final BookService bookService;
    private final Clock clock;

    /**
     * Constructs a new ReservationService.
     *
     * @param reservationDao the reservation data access object
     * @param memberDao      the member data access object
     * @param loanDao        the loan data access object
     * @param bookService    the book service
     * @param clock          the clock for date operations
     */
    public ReservationService(ReservationDao reservationDao, MemberDao memberDao, LoanDao loanDao, BookService bookService, Clock clock) {
        this.reservationDao = reservationDao;
        this.memberDao = memberDao;
        this.loanDao = loanDao;
        this.bookService = bookService;
        this.clock = clock;
    }

    /**
     * Reserves a book for a member.
     *
     * @param bookId   the ID of the book
     * @param memberId the ID of the member
     * @return the created reservation
     * @throws NotFoundException if the book or member is not found
     */
    public Reservation reserve(int bookId, int memberId) {
        Book book = bookService.findById(bookId);
        if (book == null) {
            throw new NotFoundException("Book not found: " + bookId);
        }
        
        Member member = memberDao.findById(memberId);
        if (member == null) {
            throw new NotFoundException("Member not found: " + memberId);
        }

        Reservation reservation = new Reservation(member, book, LocalDate.now(clock));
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
     * @throws NotFoundException     if the reservation is not found
     * @throws IllegalStateException if the reservation is already fulfilled
     */
    public Loan fulfill(int reservationId) {
        Reservation reservation = reservationDao.findById(reservationId);
        if (reservation == null) {
            throw new NotFoundException("Reservation not found: " + reservationId);
        }
        if (reservation.isFulfilled()) {
            throw new IllegalStateException("Reservation already fulfilled: " + reservationId);
        }

        LocalDate today = LocalDate.now(clock);
        reservation.setFulfilled(true);

        try {
            return reservationDao.transaction(() -> {
                reservationDao.update(reservation);
                Book book = bookService.borrow(reservation.getBook().getId());
                Loan loan = new Loan(reservation.getMember(), book, today, LoanPolicy.dueDate(today));
                loanDao.create(loan);
                return loan;
            });
        } catch (Exception e) {
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e);
        }
    }
}