package com.intain.loanverify.dto.validation;

import com.intain.loanverify.entity.ValidationResult;

import java.time.OffsetDateTime;

public record ValidationResultDto(
        Long id,
        String ruleCode,
        String severity,
        boolean passed,
        String fieldName,
        String expectedValue,
        String actualValue,
        String message,
        OffsetDateTime createdAt
) {
    public static ValidationResultDto from(ValidationResult r) {
        return new ValidationResultDto(
                r.getId(), r.getRuleCode(), r.getSeverity().name(), r.getPassed(),
                r.getFieldName(), r.getExpectedValue(), r.getActualValue(),
                r.getMessage(), r.getCreatedAt()
        );
    }
}
