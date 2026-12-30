# AI provider setup and evaluation

The Spring backend exposes an authenticated evaluation action for an office administrator or advocate. Both tasks use the same fictional source stored in AiGeneration. The server selects the source, provider and model. An external evaluation cannot include a caller's prompt, document or case ID.

From a signed-in development session, POST to `/api/v1/ai/evaluations/DRAFT` or `/api/v1/ai/evaluations/SUMMARY` with the usual bearer header and an empty body. The JSON result contains the operation UUID, provider, model and ordered generated sections. The sections need advocate review. The operation UUID identifies usage records and does not authorize another download or request. Each submission starts a new evaluation.

## Configuration

Supply Spring properties to the backend with a private configuration file or a secret manager. Keys never belong in the Expo bundle. Apply Flyway V2 in the isolated database first. Omitting provider, model or a positive daily limit leaves the AI action disabled. Case management remains available.

Local example (explicit evaluation candidate only):

```properties
app.ai.development.provider=ollama
app.ai.development.model=qwen3:4b
app.ai.development.ollama-port=11434
app.ai.development.daily-token-limit=20000
```

Start `OLLAMA_NO_CLOUD=1 ollama serve`, then install the chosen local model if absent. Verify the daemon's log confirms cloud is disabled before setting `app.ai.development.local-only-confirmed=true` for an authorized local document workflow. The evaluation API only accepts the built-in fixture. Real queued case workflows use authorized extracted evidence and require confirmed local-only Ollama; a configured model containing “cloud” is rejected. The operator controls the loopback daemon and model aliases. See the [Ollama local-only settings](https://docs.ollama.com/faq) and the working `LOCAL_AI_MODEL` launcher invocation in LOCAL_SETUP.md.

Groq free-plan testing requires checking the organization's actual billing plan and model permissions. Set the confirmation flag only after verifying that this credential cannot incur charges. The backend cannot independently inspect plan membership. No application feature provisions services or buys credits.

```properties
app.ai.development.provider=groq
app.ai.development.model=openai/gpt-oss-20b
app.ai.development.free-account-confirmed=true
app.ai.development.daily-token-limit=20000
```

Groq reads GROQ_API_KEY directly from the backend environment. The owner will configure it separately. Groq's model catalogue lists GPT-OSS 20B. Account availability and free-tier limits need live verification. Groq describes retained usage metadata and circumstances permitting temporary retention of inference content. Review actual account data controls, processing location and terms with the owner before proposing any change to the fictional-data boundary. [Models](https://console.groq.com/docs/models) · [Rate limits](https://console.groq.com/docs/rate-limits) · [Data controls](https://console.groq.com/docs/your-data)

The gcp, production, prod and staging profiles exclusively read the `app.ai.production.` prefix. Future integration supports an HTTPS chat-completions endpoint implementing the tested messages, max_tokens, finish_reason and usage contract. Its properties are provider=compatible, model, chat-endpoint, api-key, daily-token-limit and approved-zero-cost. Keep it disabled until a specific endpoint, account and zero-cost configuration are approved. A paid account requires a separate owner decision. A provider using a different wire protocol needs a ChatProvider adapter. One selected route is pinned through all chunks and attempts.

## Quotas and failures

For future private production workflows the internal approvedDocument entry point requires private-processing-approved=true, the zero-cost account gate and an exact match to the provider, model and endpoint approved for that source. The workflow integrating this hook must first authorize and retrieve the source and its recorded consent. Neither source consent nor these settings can be supplied through the evaluation API. Any prospective paid integration requires a separate authorization from the owner.

The daily token setting is an office allowance reset by UTC day. A PostgreSQL transaction atomically reserves a conservative estimate before each attempt. It includes UTF-8 byte length for source and instructions, 128 tokens for framing and 1,536 for output. Exact tokenizer counts vary by model. Reservations remain charged against the internal allowance after failures or shorter completions. Reported input/output tokens are stored separately when available. The ledger stores office, actor, operation, section, task, route, model, timestamp, reservation and outcome. It excludes prompt and response text.

A section contains up to 1,800 UTF-8 bytes and splits preferentially at whitespace, preserving Unicode code points and every input character. The internal local operation accepts up to eight sections and 16,000 UTF-16 units. It returns ordered sections. Full cross-section synthesis, checkpointed long jobs, persistence of reviewed drafts and export are separate product requirements.

Each call has a 5-second connection and 90-second request timeout. Each section has at most two attempts. Short transient 503 responses and explicit rate_limit_exceeded responses with short Retry-After are eligible for jittered retry. Longer or ambiguous limits return immediately. A timeout or lost response retains UNKNOWN and its reservation. Truncated or empty content fails. No automatic retry of an uncertain completion or provider change occurs. Budget exhaustion returns HTTP 429, disabled configuration returns 503 and rejected or incomplete upstream responses return 502. Review unknown attempts using operation metadata before resubmitting.

## Evaluation candidates

The route prefix also accepts chunk-token-limit (4–16,000) and output-token-limit (1–4,096). The estimates above use evaluation defaults. Set limits within the selected model's context window. Provider response bodies are capped at 256 KiB.

| Candidate | Availability and license | Hardware and quality checks |
|---|---|---|
| Qwen3 4B Q4_K_M | Ollama lists qwen3:4b at 2.5 GB. Publisher lists Apache 2.0. | Weight size excludes runtime and context memory. Measure on the target host with the real prompts. [Ollama package](https://ollama.com/library/qwen3:4b) · [Model card](https://huggingface.co/Qwen/Qwen3-4B) |
| GPT-OSS 20B | Ollama lists gpt-oss:20b. Groq lists openai/gpt-oss-20b. Publisher lists Apache 2.0. | Publisher describes 16 GB inference with MXFP4. Context length and concurrent workload affect headroom. [Ollama package](https://ollama.com/library/gpt-oss:20b) · [Model card](https://huggingface.co/openai/gpt-oss-20b) |

The adapter uses the documented [Ollama](https://docs.ollama.com/api/openai-compatibility) and [Groq](https://console.groq.com/docs/openai) chat-completions formats. LiveOllamaTest runs the same Java transport against a temporary loopback server on port 11445. Set ADVOCATE_EVAL_MODEL to the locally installed candidate and run the Maven test with `-Dtest=LiveOllamaTest`. Only fictional text is printed. The automated checks cover file ID, amount, year and the invoice number at the end of the source. Review the exact date, attribution, dispute, absence of a judicial finding, invented details, clarity, and latency in both outputs before accepting a candidate. Full legal evaluation needs multiple independent fixtures, approved languages, thresholds and an advocate's assessment.

Local evaluation on 2026-12-30 used installed Qwen3 4B and GPT-OSS 20B with a cloud-disabled Ollama 0.40.25 daemon on Apple M5 Pro (17.8 GiB graphics memory reported). Both returned parseable structured outputs with correct amounts and party names. Qwen's draft omitted the absence of a court order; its summary incorrectly asserted that the invoices were different even though the source was inconclusive. GPT-OSS preserved both disputed amounts and dates, the unresolved invoice identity, lack of court order and reconciliation request in both outputs. The local operator selected `gpt-oss:20b` for English fictional workflow testing; no production default is selected. Real sample case drafting and summarisation succeeded with expected amounts and dates preserved. Structured local requests ask for a JSON object with bounded output and separate source reference fields. Advocate review and broader language/quality evaluation remain required.
