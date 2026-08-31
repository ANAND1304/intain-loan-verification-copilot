package com.intain.loanverify.dto.summary;

import java.util.Map;

public record SummaryDto(
        long totalLoans,
        long validLoans,
        long exceptionLoans,
        long verifiedLoans,
        long rejectedLoans,
        long openExceptions,
        long criticalExceptions,
        double dataQualityScorePercent,
        Map<String, Long> exceptionsBySeverity,
        Map<String, Long> exceptionsByType
) {}
