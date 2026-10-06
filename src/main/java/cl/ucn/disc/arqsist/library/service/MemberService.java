/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Member;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class for managing library members and their interactions.
 */
public final class MemberService {

    private final MemberDao memberDao;
    private final BookDao bookDao;
    private final LoanDao loanDao;

    /**
     * Constructs a new MemberService.
     *
     * @param memberDao the member data access object
     * @param bookDao   the book data access object
     * @param loanDao   the loan data access object
     */
    public MemberService(MemberDao memberDao, BookDao bookDao, LoanDao loanDao) {
        this.memberDao = memberDao;
        this.bookDao = bookDao;
        this.loanDao = loanDao;
    }

    /**
     * Registers a new member in the library.
     *
     * @param member the member to register
     * @return the registered member
     */
    public Member register(Member member) {
        memberDao.create(member);
        return member;
    }

    /**
     * Finds all registered members.
     *
     * @return a list of all members
     */
    public List<Member> findAll() {
        return memberDao.findAll();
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
        Book book = bookDao.findById(bookId);

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookDao.update(book);

        LocalDate today = LocalDate.now();
        LocalDate dueDate = LoanPolicy.dueDate(today);
        Loan loan = new Loan(member, book, today, dueDate);
        loanDao.create(loan);
        return loan;
    }
}