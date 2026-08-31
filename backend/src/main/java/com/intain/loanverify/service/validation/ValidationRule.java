package com.intain.loanverify.service.validation;

/**
 * One independently testable validation rule. Rule codes match the
 * validation_rule_config table so each rule can be toggled on/off and have
 * its severity overridden without a code change.
 */
public interface ValidationRule {
    String getCode();
    ValidationOutcome evaluate(ValidationContext ctx);
}
