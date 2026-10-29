/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Member;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service class for managing book loans.
 */
public final class LoanService {

    private final LoanDao loanDao;
    private final MemberDao memberDao;
    private final BookService bookService;
    private final Clock clock;

    /**
     * Constructs a new LoanService.
     *
     * @param loanDao     the loan data access object
     * @param memberDao   the member data access object
     * @param bookService the book service
     * @param clock       the clock for date operations
     */
    public LoanService(LoanDao loanDao, MemberDao memberDao, BookService bookService, Clock clock) {
        this.loanDao = loanDao;
        this.memberDao = memberDao;
        this.bookService = bookService;
        this.clock = clock;
    }

    /**
     * Checks out a book for a member.
     *
     * @param memberId the ID of the member
     * @param bookId   the ID of the book
     * @return the created loan
     */
    public Loan checkout(int memberId, int bookId) {
        Member member = memberDao.findById(memberId);
        if (member == null) {
            throw new NotFoundException("Member not found: " + memberId);
        }

        LocalDate today = LocalDate.now(clock);
        LocalDate dueDate = LoanPolicy.dueDate(today);

        try {
            return loanDao.transaction(() -> {
                Book book = bookService.borrow(bookId);
                Loan loan = new Loan(member, book, today, dueDate);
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

    /**
     * Returns a borrowed book and computes any overdue fees.
     *
     * @param loanId the ID of the loan
     * @return the updated loan
     */
    public Loan returnLoan(int loanId) {
        Loan loan = loanDao.findById(loanId);
        if (loan == null) {
            throw new NotFoundException("Loan not found: " + loanId);
        }
        if (loan.isReturned()) {
            throw new IllegalStateException("Loan already returned: " + loanId);
        }

        LocalDate today = LocalDate.now(clock);
        if (today.isAfter(loan.getDueDate())) {
            loan.setOverdueFee(accruedFee(loan, today));
        }
        loan.setReturned(true);
        loan.setReturnDate(today);

        try {
            return loanDao.transaction(() -> {
                bookService.returnCopy(loan.getBook().getId());
                loanDao.update(loan);
                return loan;
            });
        } catch (Exception e) {
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e);
        }
    }

    /**
     * Finds all loans, calculating accrued fees for open overdue ones.
     *
     * @return a list of all loans
     */
    public List<Loan> findAll() {
        return withAccruedFees(loanDao.findAll());
    }

    /**
     * Finds all currently overdue loans.
     *
     * @return a list of overdue loans
     */
    public List<Loan> overdueLoans() {
        LocalDate today = LocalDate.now(clock);
        List<Loan> overdues = loanDao.findAll().stream()
                .filter(loan -> !loan.isReturned() && loan.getDueDate().isBefore(today))
                .collect(Collectors.toList());
        return withAccruedFees(overdues);
    }

    /**
     * Calculates and sets accrued fees for a list of open overdue loans.
     *
     * @param loans the list of loans
     * @return the list of loans with fees set
     */
    private List<Loan> withAccruedFees(List<Loan> loans) {
        LocalDate today = LocalDate.now(clock);
        for (Loan loan : loans) {
            if (!loan.isReturned() && today.isAfter(loan.getDueDate())) {
                loan.setOverdueFee(accruedFee(loan, today));
            }
        }
        return loans;
    }

    /**
     * Computes the accrued fee for an overdue loan.
     *
     * @param loan  the loan
     * @param today the current date
     * @return the calculated fee
     */
    private double accruedFee(Loan loan, LocalDate today) {
        long days = ChronoUnit.DAYS.between(loan.getDueDate(), today);
        return days * LoanPolicy.FEE_PER_DAY;
    }
}