---
name: add-core-case
description: Add a new pinned test case to a :core fixture (guide or scan) for a bug or a new rule, without loosening existing cases. Use when a phone check shows wrong guide/scan behaviour.
metadata:
  internal: "true"
---

# Add a :core case

1. Reproduce the wrong behaviour as pure inputs (gravity vector, box, histogram bins, API response JSON, gyro deltas). Take numbers from the owner's report or logcat, never invent "nice" ones.
2. Work out the expected output **by hand from the rule file** (`.agents/rules/guide-engine.md` / `ai-scan.md`). Show the calculation in your reply.
3. If the expected output contradicts the rule file, the rule is the problem: stop and propose a rule change (new ADR) to the owner instead of adding the case.
4. Append the case with the next free id (e.g. `P14`, `S12`) and a short `desc`. Never edit or delete existing cases or tolerances.
5. Run `.\gradlew.bat :core:test` and show the new case FAILING on current code, then fix the code, then show all passing.
6. Note in `docs/PROGRESS.md` which case was added and why. Mention in your reply that Adaya should re-check the new expectation against the reference implementation.
