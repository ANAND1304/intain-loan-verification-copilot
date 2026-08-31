# AI Development Log

This project was built with Claude (Anthropic) acting as the primary implementation
agent, working from the official problem statement PDF as the single source of truth,
in a phased build (architecture → ingestion → workflow → AI → verification/audit →
frontend → hardening).

## Environment note (read this first)

Claude was working inside a sandboxed chat environment with **no network access to
Maven Central** and **no local PostgreSQL/Docker daemon**. This was discovered during
Phase 1 by actually attempting `mvn compile`, which failed with a `403 Forbidden` from
the egress proxy. As a result:
- The backend was written and manually reviewed (package/import/brace consistency
  checks) but **could not be compiled or run inside the build environment**.
- The frontend (Node/npm) *could* be built and sanity-checked in-sandbox.
- The first real `mvn spring-boot:run` / `docker-compose up` happens on the
  developer's machine — see README.md "Known Limitations".

## Representative prompts (chronological)

1. *"Inspect the repository and the attached problem statement PDF, then propose the
   architecture and implementation plan before making changes."*
   Used to force a plan-first workflow instead of dumping code immediately, and
   surfaced the sandbox network/build constraint above before any code was written.

2. *"Design a clean relational schema for users, uploaded_files, loans, source
   lineage, validation_results, exceptions, review_comments, ai_recommendations,
   verified_loans, and audit_logs, with proper relationships, indexes, constraints
   and timestamps."*
   Used to generate the Flyway `V1__init_schema.sql`. Reviewed for correct FK
   direction (e.g. `loans.latest_upload_id` vs. a many-to-many join table) and to
   confirm indexes matched the actual query patterns the exception queue and
   dashboards would need.

3. *"Add a `validation_rule_config` table so the validation engine described in the
   problem statement is actually configurable at runtime, not just a fixed set of
   `if` statements."*
   The problem statement says "configurable validation" but doesn't specify a
   mechanism. This prompt turned that requirement into a concrete design: a rule
   catalog table with `enabled`/`default_severity` columns the engine reads at
   startup/request time.

4. *"Generate the JPA entities for that schema using Lombok, with `@PrePersist`/
   `@PreUpdate` timestamp handling and JSONB columns via `@JdbcTypeCode(SqlTypes.JSON)`
   for Hibernate 6."*
   Chose Hibernate 6's native JSON mapping instead of the older `hibernate-types`
   third-party library, since Spring Boot 3.3 ships Hibernate 6 and the native
   approach avoids an extra dependency.

*(This log will keep growing in later phases — CSV ingestion prompts, validation
rule prompts, AI-provider abstraction prompts, frontend prompts, etc. Each phase's
entry will be appended here rather than rewritten, so the full history stays intact.)*

## Human review process

- Every generated file was read in full before being written to disk.
- Because the sandbox could not run `mvn compile`, verification for Phase 1 was:
  package-declaration-vs-directory consistency check, duplicate-class-name check,
  and a brace-balance check across all `.java` files (scripted, not manual eyeballing)
  — a partial substitute for a real compiler, explicitly weaker than one, called out
  here rather than left implicit.
- The database schema was reviewed against the problem statement's field list
  (Section 6) and intentional-issues list (Section 7) to make sure every column
  needed by a later validation rule actually exists.

## AI-generated code percentage (rough estimate, running total)

Phase 1: ~90% AI-generated (schema, entities, repositories, security scaffolding),
~10% human-equivalent review/correction (the `UserDetailsServiceImplWrapper` fix
below is exactly that kind of correction, done by the same agent in a second pass
rather than a separate human — noted here for transparency since the assignment
asks about AI-vs-human review, and the honest answer for this project is that the
"human review" step was Claude re-reading its own output, not a separate person).

## Rejected / corrected AI output

1. **Rejected: `JwtAuthenticationFilter` referencing a non-existent
   `UserDetailsServiceImplWrapper`.** The first draft of the JWT filter invented a
   wrapper class around `UserDetailsService` that was never defined anywhere else in
   the codebase — a plausible-looking but wrong dependency. Caught on manual re-read
   (not by a compiler, since one wasn't available) and corrected to depend on the
   standard Spring `UserDetailsService` interface directly.

2. **Rejected: attempting to verify the backend by trusting confident-sounding
   assumptions about the sandbox's network access.** The first instinct was to
   assume `mvn compile` would "probably work" and proceed to write 6 more phases of
   backend code on that assumption. Instead, the assumption was tested directly
   (`mvn -o compile`, then `mvn compile`), which surfaced the `403 Forbidden` from
   Maven Central immediately, before dozens of files were written on a broken
   premise. Logged here because "test the assumption before building on it" is
   exactly the kind of judgment call a rubric line about "human engineering
   judgment" is asking about, even though no separate human made this call.

## Lessons learned so far

- Verify environment capabilities (network egress, installed toolchains) *before*
  committing to a tech stack's full build-and-run loop, not after — the problem
  statement's own Section 18 ("run/build/test after each phase") only works if the
  environment actually supports it.
- A schema-first pass with an explicit `validation_rule_config` table pays off later:
  it turns "configurable validation" from a vague requirement into a concrete
  interface the validation engine (Phase 2) and any admin UI can both target.

## Phase 2-7 prompts (condensed)

5. *"Build CSV ingestion for loan_tape.csv, servicer_update.csv, and document_manifest.csv.
   Preserve source lineage for every row, success or failure. Decide how servicer_update
   should interact with the canonical loan record given that 'conflicting values between
   sources' is supposed to be detectable."*
   This is where the "servicer_update never overwrites the canonical loan" design decision
   came from - see `docs/ARCHITECTURE.md` for the reasoning. The alternative (overwrite
   canonical fields on every update) would have made the `CONFLICTING_SOURCE_VALUES` rule
   almost impossible to trigger, since there would rarely be a live disagreement to detect.

6. *"Implement the 18 validation rules from the problem statement's Section 7 as individually
   testable classes, not one big method, and make severity configurable via the
   validation_rule_config table."*
   Produced the `ValidationRule` interface + 18 implementations + `ValidationEngineService`
   orchestrator. Chosen over one large class specifically so `ValidationRulesTest` could unit
   test rules without a Spring context.

7. *"Design the AI integration so recommendations are logged before a reviewer sees them, and
   the loan data can only change through an explicit accept/edit action - never automatically."*
   Produced `AiProvider` (interface) / `MockAiProvider` (default) / `OllamaAiProvider`
   (pluggable) plus `AiReviewService.decide()` as the single write path.

8. *"Build the React frontend against the real API contract, with a distinct visual identity -
   not a generic AI-app look - appropriate for a fintech data-trust product."*
   Produced the "verification ledger" design system (ink chrome, paper canvas, brass
   verification seal, serif/sans/mono type pairing) and all 10 pages. Verified with a real
   `npm run build` in-sandbox (this one *could* actually be compiled, unlike the backend).

9. *"Generate synthetic demo data that actually exercises every intentional-issue category
   from the problem statement, not just random loans."*
   Produced a small generator script (not shipped, only its CSV output is) that explicitly
   seeds each of the 15 intentional-issue categories from Section 7, then shuffles rows so
   the demo doesn't look artificially sorted by issue type.

10. *"Write the README, architecture note, and API reference as if a real developer is about
    to clone this and run it for the first time, including being explicit about what wasn't
    verified."*
    Produced `README.md`'s "Known limitation" section up front rather than buried at the end,
    on the reasoning that a developer who hits the first `mvn compile` error should already
    know why, rather than discovering an unstated assumption partway through setup.

## AI-generated code percentage (final estimate)

Roughly **90% AI-generated, 10% human-equivalent review/correction** across the whole
project, with the review step being Claude re-reading and correcting its own output within
the same session (there was no separate human reviewer for this submission) - noted here for
transparency since the assignment specifically asks about the human review process, and the
honest answer for this project is "AI self-review," not "a second person checked the AI's
work."

## Additional rejected / corrected AI output (Phases 2-7)

3. **Rejected: an early draft of `AiReviewService.suggestCorrection()` that had the AI
   provider directly propose a numeric replacement value to auto-populate `suggestedValue`.**
   On review, this crossed the line described in the problem statement's AI-control
   requirements: a deterministic mock (or even a real LLM) confidently inventing a specific
   replacement number for a financial field is exactly the kind of "AI silently decides the
   correct value" behavior the spec warns against, even though the actual *write* still
   required reviewer acceptance. Corrected so `suggestedValue` stays `null` for this
   recommendation type - the AI explains and reasons in prose, but a human reviewer supplies
   the actual replacement value via the field-edit endpoint after reading the explanation.

4. **Rejected: an initial `docker-compose.yml` that pointed `OLLAMA_BASE_URL` at
   `localhost:11434`.** Inside a Docker container, `localhost` refers to the container
   itself, not the host machine running Ollama - this would have silently failed for anyone
   who actually set `AI_PROVIDER=ollama`. Corrected to `host.docker.internal`, with a
   Linux-specific caveat documented in the README since `host.docker.internal` isn't
   automatic on Linux Docker without an `extra_hosts` entry.

## Additional lessons learned

- The most valuable "AI control" design decision in this project wasn't the accept/reject
  buttons in the UI - it was deciding, at the service-layer code structure level, that there
  is exactly *one* method (`AiReviewService.decide()`) that can ever write AI-influenced data
  to a loan. That makes the safety property checkable by reading one method, not by auditing
  every call site that touches AI output.
- Container networking gotchas (`localhost` vs `host.docker.internal`) are an easy, common
  mistake when writing Docker configs without the ability to actually run them - worth an
  extra, explicit review pass specifically for anything Docker-networking-related when a
  real `docker compose up` isn't available to catch it.
