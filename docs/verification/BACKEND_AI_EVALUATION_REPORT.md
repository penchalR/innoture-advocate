# Backend AI Evaluation Report

## Architecture & Controls Verified (Mocked / Local HTTP Fixtures)
- `AiEvaluationController` / `AiGeneration` / `AiRoute` / `AiUsage` / `ChatCompletionsProvider`:
  - Provider-independent Spring backend; external free-tier evaluation strictly processes server-owned fictional fixture (`AI-08`), never client-supplied text.
  - Zero paid budget (`₹0`) enforced by disabled defaults and explicit free-account confirmation flag (`AI-09`).
  - Atomic PostgreSQL daily token reservation (`V2__ai_usage.sql`), UTF-8 chunking, bounded retries, and `UNKNOWN` state retention on lost/timed-out responses.
  - `AiJobService` (`V4`): `QUEUED → RUNNING → SUCCEEDED / RETRY_WAIT / FAILED / CANCELLED`, `ON CONFLICT DO NOTHING` idempotency, `FOR UPDATE SKIP LOCKED`, expired-lease recovery, and cancelled late-write rejection.
  - `AiJobWorker`: disabled by default; re-checks persisted `active` + `role` before execution (`account_revoked` on deactivated users).
  - `SourceRefValidator` (`V5`): rejects unknown/foreign/cross-case/deleted/out-of-range source citations (`400`) and flags unmatched currency/4-digit-year tokens.

## Live Model Evidence (Prior Checkpoint — Skipped in Ordinary Suite)
- `LiveOllamaTest`: **4 tests skipped** in default Maven run (opt-in only; requires local Ollama daemon with `OLLAMA_NO_CLOUD=1`). Not counted as passed.
- Prior local Qwen3 4B runs recorded in `docs/AI_MODEL_EVALUATION.md`: L-204 draft returned an incomplete response and was rejected; factual summary mislabelled evidentiary limitations as "Findings." **No default model has been selected.**
- Groq live test: **BLOCKED** pending owner-configured `GROQ_API_KEY` and free-tier account confirmation.

## Remaining AI Gaps
- Multilingual evaluation dataset across English, Telugu, and Hindi with practicing-advocate-approved thresholds.
- Prompt-injection red-team suite against real approved models.
- Production AI provider, privacy/retention terms, and budget decision.
- Wiring `AiJobWorker` from fictional-only evaluation to authorized real-document workflows (requires explicit privacy/consent approval).
