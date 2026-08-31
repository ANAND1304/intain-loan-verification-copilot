package com.intain.loanverify.service.ai;

/**
 * Pluggable AI backend. The rest of the app only depends on this interface,
 * never on a concrete provider, so swapping mock <-> Ollama <-> a future
 * hosted-LLM provider is a one-property change (app.ai.provider).
 */
public interface AiProvider {

    /** Identifier persisted alongside every recommendation for traceability. */
    String getModelName();

    /** Single free-form completion call; callers build the full prompt. */
    String complete(String prompt);
}
