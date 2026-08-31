package com.intain.loanverify.service.ingestion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Best-effort, tolerant parsing of raw CSV string values. Returns null on
 * anything unparseable rather than throwing, so a single bad cell degrades
 * to "field is null, and INVALID_DATE_FORMAT / INVALID_NUMERIC_VALUE will
 * flag it" instead of aborting the whole row.
 */
public final class CsvFieldParser {

    private CsvFieldParser() {}

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,       // 2024-01-31
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("M/d/yyyy")
    );

    public static String str(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static LocalDate date(String raw) {
        String v = str(raw);
        if (v == null) return null;
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try {
                return LocalDate.parse(v, fmt);
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        return null;
    }

    public static OffsetDateTime dateTime(String raw) {
        String v = str(raw);
        if (v == null) return null;
        try {
            return OffsetDateTime.parse(v);
        } catch (DateTimeParseException ignored) {
            // fall through to date-only parsing
        }
        LocalDate d = date(v);
        return d != null ? d.atStartOfDay().atOffset(java.time.ZoneOffset.UTC) : null;
    }

    public static BigDecimal decimal(String raw) {
        String v = str(raw);
        if (v == null) return null;
        try {
            return new BigDecimal(v);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static Integer integer(String raw) {
        String v = str(raw);
        if (v == null) return null;
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
