package com.intain.loanverify.dto.exceptionqueue;

import jakarta.validation.constraints.NotBlank;

public record CommentRequest(@NotBlank String commentText) {}
