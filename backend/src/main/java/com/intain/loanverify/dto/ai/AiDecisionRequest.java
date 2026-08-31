package com.intain.loanverify.dto.ai;

import jakarta.validation.constraints.NotBlank;

/** decision: ACCEPTED | REJECTED | EDITED. editedValue only required when EDITED. */
public record AiDecisionRequest(
        @NotBlank String decision,
        String editedValue,
        String reviewerComment
) {}
