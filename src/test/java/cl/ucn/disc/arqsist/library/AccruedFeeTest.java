package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.service.BookService;
import cl.ucn.disc.arqsist.library.service.LoanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AccruedFeeTest {

    private LoanService loanService;

    @BeforeEach
    void setUp() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");
        BookDao bookDao = new BookDao(db.connectionSource());
        MemberDao memberDao = new MemberDao(db.connectionSource());
        LoanDao loanDao = new LoanDao(db.connectionSource());

        Clock clock = Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);
        BookService bookService = new BookService(bookDao);
        loanService = new LoanService(loanDao, memberDao, bookService, clock);

        Book book = new Book("Refactoring", "Martin Fowler", "9780201485677", 2);
        bookDao.create(book);

        Member member = new Member("Ada Lovelace", "ada@example.com");
        memberDao.create(member);

        // Préstamo atrasado (Venció el 2025-12-22)
        Loan overdue = new Loan(member, book, LocalDate.parse("2025-12-01"), LocalDate.parse("2025-12-22"));
        loanDao.create(overdue);

        // Préstamo activo (Vence en el futuro respecto al reloj)
        Loan active = new Loan(member, book, LocalDate.parse("2026-01-10"), LocalDate.parse("2026-01-31"));
        loanDao.create(active);
    }

    @Test
    void findAllCalculatesAccruedFees() {
        List<Loan> loans = loanService.findAll();
        
        for (Loan loan : loans) {
            if (loan.getDueDate().isEqual(LocalDate.parse("2025-12-22"))) {
                assertEquals(24.0, loan.getOverdueFee(), "Overdue loan should have 24.0 fee");
            } else {
                assertEquals(0.0, loan.getOverdueFee(), "Active loan should have 0.0 fee");
            }
        }
    }
}