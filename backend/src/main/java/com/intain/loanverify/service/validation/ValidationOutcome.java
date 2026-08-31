package com.intain.loanverify.service.validation;

/**
 * Result of a single rule evaluated against a single loan.
 * One of these is persisted as a ValidationResult row, pass or fail,
 * so the engine produces a full explainable trail (not just failures).
 */
public record ValidationOutcome(
        String ruleCode,
        boolean passed,
        String fieldName,
        String expectedValue,
        String actualValue,
        String message
) {
    public static ValidationOutcome pass(String ruleCode, String message) {
        return new ValidationOutcome(ruleCode, true, null, null, null, message);
    }

    public static ValidationOutcome fail(String ruleCode, String fieldName,
                                          String expected, String actual, String message) {
        return new ValidationOutcome(ruleCode, false, fieldName, expected, actual, message);
    }
}
