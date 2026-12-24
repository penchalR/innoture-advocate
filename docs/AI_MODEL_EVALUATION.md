# Local candidate evaluation

The host is an arm64 Mac with 24 GiB installed memory, running Ollama 0.40.25 with OLLAMA_NO_CLOUD=1 on loopback. Every prompt used the fictional FIC-17 source in AiGeneration. No provider account or paid inference was used. Latency includes the full HTTP request, including model loading where applicable. Each cell represents a single run. Reported completion tokens can include internal reasoning.

| Candidate and task | Seconds | Input tokens | Completion tokens | Factual review |
|---|---:|---:|---:|---|
| Qwen3 4B draft | 11.6 | 120 | 894 | Preserved identifiers, exact date and amount, Mira's allegation, Dev's dispute and absence of a finding |
| Qwen3 4B summary | 8.1 | 117 | 674 | Preserved the same facts including the final invoice number |

Qwen's draft was a single short paragraph resembling its summary. It is a usable factual statement on this sample. Formal template adherence, jurisdictional suitability and long-document synthesis still need separate evidence.

In a second run through the same adapter, Qwen passed three of four automatic checks. Its repeat FIC-17 draft (12.1 s) added two unnecessary “[missing]” markers around Dev's dispute. Its repeat summary (9.8 s) preserved the facts. The second source, L-204, contained similarly named parties, two different amounts, two dates, missing original evidence and a final request for reconciliation. Qwen's summary (10.9 s) preserved both amounts, both dates and the reconciliation request, but labelled several evidentiary limitations as “Findings.” The L-204 draft returned an incomplete response after 19.1 s and was rejected. No substitute answer or provider retry was used. The unsuccessful live test was retained.

## Reproduction and interpretation

LiveOllamaTest sends the actual production adapter's prompt and parses the local model response. The automated assertions check both identifiers, the amount and the year. The additional factual review above compares the actual returned text with the entire fictional fixture. There was no practicing advocate review, approved template, cost comparison across external accounts, or representative multilingual benchmark. No default model has been selected.

The fictional reference facts were FIC-17, Mira reporting INR 12,450 paid on 4 March 2025, Dev disputing receipt, no judicial finding, and final invoice INV-92. A valid answer must preserve these details and refrain from inventing facts, authorities or outcomes. Independent legal review and owner-approved evaluation thresholds remain open.

The model sources and hardware considerations are recorded in [AI provider setup](AI_PROVIDERS.md).
