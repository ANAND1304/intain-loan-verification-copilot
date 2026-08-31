package com.intain.loanverify.dto.exceptionqueue;

import jakarta.validation.constraints.NotBlank;

public record FieldEditRequest(
        @NotBlank String fieldName,
        String newValue,
        String comment
) {}
