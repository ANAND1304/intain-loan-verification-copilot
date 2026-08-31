package com.intain.loanverify.service.validation;

import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.service.validation.rules.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure unit tests against individual rule classes - no Spring context needed,
 * since each ValidationRule is a plain, stateless POJO. This is the payoff
 * of keeping rules as small independent classes instead of one large method.
 */
class ValidationRulesTest {

    private ValidationContext ctxFor(Loan loan) {
        return new ValidationContext(loan, null, null, List.of(), OffsetDateTime.now());
    }

    @Test
    void negativePrincipal_fails_whenBelowZero() {
        Loan loan = Loan.builder().loanId("L1").originalPrincipal(new BigDecimal("-500")).build();
        ValidationOutcome outcome = new NegativePrincipalRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
        assertEquals(NegativePrincipalRule.CODE, outcome.ruleCode());
    }

    @Test
    void negativePrincipal_passes_whenNonNegative() {
        Loan loan = Loan.builder().loanId("L1").originalPrincipal(new BigDecimal("10000")).build();
        ValidationOutcome outcome = new NegativePrincipalRule().evaluate(ctxFor(loan));
        assertTrue(outcome.passed());
    }

    @Test
    void balanceExceedsPrincipal_fails_whenBalanceHigher() {
        Loan loan = Loan.builder().loanId("L1")
                .originalPrincipal(new BigDecimal("10000"))
                .currentBalance(new BigDecimal("12000"))
                .build();
        ValidationOutcome outcome = new BalanceExceedsPrincipalRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void maturityBeforeOrigination_fails_whenOutOfOrder() {
        Loan loan = Loan.builder().loanId("L1")
                .originationDate(LocalDate.of(2024, 6, 1))
                .maturityDate(LocalDate.of(2024, 1, 1))
                .build();
        ValidationOutcome outcome = new MaturityBeforeOriginationRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void maturityBeforeOrigination_passes_whenInOrder() {
        Loan loan = Loan.builder().loanId("L1")
                .originationDate(LocalDate.of(2024, 1, 1))
                .maturityDate(LocalDate.of(2034, 1, 1))
                .build();
        ValidationOutcome outcome = new MaturityBeforeOriginationRule().evaluate(ctxFor(loan));
        assertTrue(outcome.passed());
    }

    @Test
    void invalidStateCode_fails_forUnknownCode() {
        Loan loan = Loan.builder().loanId("L1").borrowerState("ZZ").build();
        ValidationOutcome outcome = new InvalidStateCodeRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void invalidStateCode_passes_forKnownCode() {
        Loan loan = Loan.builder().loanId("L1").borrowerState("CA").build();
        ValidationOutcome outcome = new InvalidStateCodeRule().evaluate(ctxFor(loan));
        assertTrue(outcome.passed());
    }

    @Test
    void closedWithPositiveBalance_fails_whenClosedButOwesMoney() {
        Loan loan = Loan.builder().loanId("L1").paymentStatus("CLOSED").currentBalance(new BigDecimal("500")).build();
        ValidationOutcome outcome = new ClosedWithPositiveBalanceRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void paymentStatusDpdMismatch_fails_whenCurrentButPastDue() {
        Loan loan = Loan.builder().loanId("L1").paymentStatus("CURRENT").daysPastDue(45).build();
        ValidationOutcome outcome = new PaymentStatusDpdMismatchRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void interestRateOutOfRange_fails_whenAboveMax() {
        Loan loan = Loan.builder().loanId("L1").interestRate(new BigDecimal("55")).build();
        ValidationOutcome outcome = new InterestRateOutOfRangeRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
    }

    @Test
    void requiredFields_fails_whenBorrowerIdMissing() {
        Loan loan = Loan.builder().loanId("L1")
                .originationDate(LocalDate.now())
                .originalPrincipal(new BigDecimal("1000"))
                .currentBalance(new BigDecimal("500"))
                .borrowerState("CA")
                .paymentStatus("CURRENT")
                .build();
        ValidationOutcome outcome = new RequiredFieldsRule().evaluate(ctxFor(loan));
        assertFalse(outcome.passed());
        assertTrue(outcome.fieldName().contains("borrower_id"));
    }
}
