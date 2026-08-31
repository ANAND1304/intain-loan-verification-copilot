package com.intain.loanverify.dto.loan;

import com.intain.loanverify.dto.ai.AiRecommendationDto;
import com.intain.loanverify.dto.exceptionqueue.ReviewCommentDto;
import com.intain.loanverify.dto.validation.ValidationResultDto;

import java.util.List;

public record LoanDetailDto(
        LoanDto loan,
        List<ValidationResultDto> validationResults,
        List<ReviewCommentDto> reviewHistory,
        List<AiRecommendationDto> aiRecommendations,
        Long openExceptionId
) {}
