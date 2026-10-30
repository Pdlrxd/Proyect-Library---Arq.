/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import java.time.LocalDate;

/**
 * Policy rules for library loans, including due dates and fees.
 */
public class LoanPolicy {

    /**
     * The standard loan period in days.
     */
    public static final int DUE_DAYS = 21;

    /**
     * The penalty fee per day for overdue loans.
     */
    public static final double FEE_PER_DAY = 1.0;

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private LoanPolicy() {
    }

    /**
     * Calculates the due date for a loan based on the loan date.
     *
     * @param loanDate the date the loan was created
     * @return the calculated due date
     */
    public static LocalDate dueDate(LocalDate loanDate) {
        return loanDate.plusDays(DUE_DAYS);
    }
}