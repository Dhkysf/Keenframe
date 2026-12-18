# Pinned :core fixtures

These JSON files are the acceptance data for `:core`. They were computed by an
independent reference implementation of `.agents/rules/guide-engine.md` and
`.agents/rules/ai-scan.md` (kept by the planner, not shipped).

- **Never edit an expected value, a tolerance, or delete a case** to make a test pass.
  A mismatch means the code (or the spec wording) is wrong: report case id, expected, actual.
- New cases: follow `.agents/skills/add-core-case/SKILL.md` (append with the next free id).
- `scan/responses/Sxx.json` are raw Gemini `generateContent` responses (self-written, fictional).
  `scan/expected.json` holds the validator output for each.
- All scenes, boxes and texts are fictional. No real photos, faces, or API keys.
