---
trigger: glob
globs: "core/src/test/**, app/src/test/**, app/src/androidTest/**"
description: Test layout, how to load the pinned JSON fixtures, tolerances, fail-first discipline, and what can and cannot be tested by the agent.
---

# Testing

## Layout
- `:core` tests: `core/src/test/kotlin/io/github/dhkysf/keenframe/core/...` with `kotlin.test` (JUnit runner). Run: `.\gradlew.bat :core:test`.
- Fixtures: `core/src/test/resources/guide/*.json` and `core/src/test/resources/scan/**`. Load them from the classpath (`javaClass.getResource("/guide/level_cases.json")`) with kotlinx-serialization (`Json.parseToJsonElement`). One parameterised-style test per fixture file that loops over every case and reports the case `id` in the failure message.
- `:app` unit tests (`app/src/test`) only for small adapters (e.g. box mapping with rotation/mirroring). No Robolectric, no instrumentation tests in v0.1.

## Pinned fixtures (do not edit expectations)
| File | Spec section | Cases |
|---|---|---|
| `guide/level_cases.json` | guide-engine §A | L01–L10 + hysteresis sequence (7 steps) |
| `guide/lowpass_cases.json` | guide-engine §A | 3 steps |
| `guide/placement_cases.json` | guide-engine §B | P01–P13 |
| `guide/exposure_cases.json` | guide-engine §C | E01–E11 |
| `guide/combine_cases.json` | guide-engine §D | C01–C07 + ready sequence (8 steps) |
| `scan/target_cases.json` | guide-engine §E | square_box (5) + T01–T07 |
| `scan/request_golden.json` | ai-scan Request | R01, R02, test_key |
| `scan/responses/S01..S13.json` + `scan/expected.json` | ai-scan Response validation | S01–S13 (+ EV with step 1/3 for S01, S03) |
| `scan/error_cases.json` | ai-scan Errors | 10 |
| `scan/equivalent_exposure_cases.json` | ai-scan Scene presets | X01–X05 |
| `scan/providers/request_golden.json` | ai-scan Other providers | PR01–PR04, TK-OPENAI/OPENROUTER/ANTHROPIC, chat_schema |
| `scan/providers/responses/PO01..PO07.json`, `PA01..PA04.json` + `scan/providers/expected.json` | ai-scan Other providers | PO01–PO07, PA01–PA04 |
| `scan/providers/error_cases.json` | ai-scan Other providers | 10 |

- Every fixture was produced by an independent reference implementation of the spec text. A mismatch means the code (or the spec wording) is wrong: report the case id, expected vs actual, and your reading of the spec. **Never change an expected value, a tolerance, or delete a case.**
- Compare floats with the file's `tolerance` (normalized 0.001, degrees 0.01, EV 0.001). Compare enums/strings exactly. `null` in a fixture means the field must be absent/null.
- In `exposure_cases.json` `evStep` is rounded to 6 decimals; build the exact step in the test (`1.0/6`, `1.0/3`, `0.5`).
- Request golden: compare parsed JSON trees, not strings.

## Fail-first
- A bug fix starts with a test (or a new pinned case via the `add-core-case` skill) that fails on the current code. Show the failing run in your reply, then the passing run.

## What the agent cannot test
- Camera output, sensors, ML Kit on real frames, haptics, TalkBack, the real Scan API call, Xiaomi behaviour. These go into the owner checklist in your reply (see the `phone-check` skill).
