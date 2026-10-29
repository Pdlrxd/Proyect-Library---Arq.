package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.dao.BookDao;
import cl.ucn.disc.arqsist.library.dao.LoanDao;
import cl.ucn.disc.arqsist.library.dao.ReservationDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.model.Loan;
import cl.ucn.disc.arqsist.library.model.Reservation;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSeedTest {

    @Test
    void seedIsIdempotentAndConsistent() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");
        db.seedIfEmpty();

        LoanDao loanDao = new LoanDao(db.connectionSource());
        ReservationDao reservationDao = new ReservationDao(db.connectionSource());
        BookDao bookDao = new BookDao(db.connectionSource());

        List<Loan> loans = loanDao.findAll();
        List<Reservation> reservations = reservationDao.findAll();

        assertEquals(3, loans.size(), "Should have exactly 3 loans");
        assertEquals(1, reservations.size(), "Should have exactly 1 reservation");

        LocalDate today = LocalDate.now();
        long overdueCount = loans.stream()
                .filter(l -> !l.isReturned() && l.getDueDate().isBefore(today))
                .count();
        assertEquals(1, overdueCount, "Should have exactly 1 overdue loan");

        for (Loan loan : loans) {
            if (!loan.isReturned()) {
                Book book = bookDao.findById(loan.getBook().getId());
                assertTrue(book.getAvailableCopies() < book.getTotalCopies(),
                        "Book with open loan should have fewer available copies");
            }
        }

        // Llamar por segunda vez para verificar que no duplique registros (idempotencia)
        db.seedIfEmpty();

        assertEquals(3, loanDao.findAll().size(), "Count should not change after second seed");
        assertEquals(1, reservationDao.findAll().size(), "Count should not change after second seed");
    }
}