# Project record

## Objective

Write and validate backup and disaster recovery runbooks from an inventory file: RPO/RTO per system, restore steps, test cadence, gaps between backup frequency and RPO. Offline

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 367931 / 221566 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.2572 |

## Factory run sk081 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4348 | 128000 | 0 | 8412 | 0.6448 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4348 | 69602 | 0 | 8412 | 0.3528 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 8 | 1471 | 9077 | 62158 | 0.0436 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 12 | 4664 | 32290 | 131814 | 0.1406 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 12 | 1829 | 13714 | 115026 | 0.0641 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 33381 | 16000 | 0 | 0 | 0.0113 |

Total: $1.2572. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
