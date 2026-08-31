package com.intain.loanverify.service.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic, dependency-free AI provider. Default (app.ai.provider=mock)
 * so the demo always works with zero external services. It parses simple
 * cues out of the prompt (rule codes, field names) and returns a templated
 * but genuinely prompt-specific response - not a single hardcoded string -
 * so the reviewer UI shows something concretely useful even with no LLM
 * running.
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiProvider implements AiProvider {

    @Override
    public String getModelName() {
        return "mock-rule-based-v1";
    }

    @Override
    public String complete(String prompt) {
        String lower = prompt.toLowerCase();

        if (lower.contains("task: explain")) {
            return explainFromPrompt(prompt);
        }
        if (lower.contains("task: suggest_correction")) {
            return suggestCorrectionFromPrompt(prompt);
        }
        if (lower.contains("task: compare_conflict")) {
            return compareConflictFromPrompt(prompt);
        }
        if (lower.contains("task: reviewer_notes")) {
            return "Reviewer notes: Record reviewed against the flagged validation rule(s). "
                    + "Recommend verifying against the source system before final approval.";
        }
        if (lower.contains("task: severity_classification")) {
            if (lower.contains("critical")) return "CRITICAL";
            if (lower.contains("warning")) return "WARNING";
            return "INFO";
        }
        if (lower.contains("task: summary")) {
            return summarizeFromPrompt(prompt);
        }
        return "No specific guidance available for this request.";
    }

    private String explainFromPrompt(String prompt) {
        String rule = extractBetween(prompt, "RULE_CODE:", "\n");
        String message = extractBetween(prompt, "MESSAGE:", "\n");
        return "This exception was raised by rule " + rule.trim() + ". "
                + message.trim() + " "
                + "In plain terms: the value recorded for this loan does not satisfy the check the "
                + "rule performs, which usually means either the source data has an error, or the "
                + "field genuinely changed and the record simply hasn't been reconciled yet.";
    }

    private String suggestCorrectionFromPrompt(String prompt) {
        String field = extractBetween(prompt, "FIELD:", "\n");
        String actual = extractBetween(prompt, "ACTUAL:", "\n");
        String expected = extractBetween(prompt, "EXPECTED:", "\n");
        return "Suggested correction for '" + field.trim() + "': the current value '" + actual.trim()
                + "' does not satisfy '" + expected.trim() + "'. Consider re-pulling this field from the "
                + "servicer system of record and re-entering it, rather than guessing a replacement value - "
                + "this AI cannot verify against a ground truth source, only flag the inconsistency.";
    }

    private String compareConflictFromPrompt(String prompt) {
        String field = extractBetween(prompt, "CONFLICT_FIELD:", "\n");
        String tapeValue = extractBetween(prompt, "TAPE_VALUE:", "\n");
        String updateValue = extractBetween(prompt, "UPDATE_VALUE:", "\n");
        return "For '" + field.trim() + "', the loan tape shows '" + tapeValue.trim()
                + "' while the servicer update shows '" + updateValue.trim() + "'. "
                + "The servicer update is generally the more recent source for balance and status fields, "
                + "so it is the more likely reliable value - but this should be confirmed with the servicer "
                + "before overwriting the canonical record, since update files can also contain their own errors.";
    }

    private String summarizeFromPrompt(String prompt) {
        String count = extractBetween(prompt, "EXCEPTION_COUNT:", "\n");
        return "This batch contains " + count.trim() + " open exception(s). Most common issues relate to "
                + "data-quality checks such as missing fields, date/numeric parsing failures, and "
                + "cross-source disagreements. Recommend triaging CRITICAL-severity items first.";
    }

    private String extractBetween(String text, String startMarker, String endMarker) {
        int start = text.indexOf(startMarker);
        if (start < 0) return "unknown";
        start += startMarker.length();
        int end = text.indexOf(endMarker, start);
        if (end < 0) end = text.length();
        return text.substring(start, end).trim();
    }
}
