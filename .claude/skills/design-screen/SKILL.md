---
name: design-screen
description: Design a new or changed screen with the user, or review the UX and UI of an existing one, using the Spark library. Use before planning any feature that changes the UI, and when the user asks if a screen looks good, is easy to use, or can be improved.
---

# Design or review a screen

Read [ux-checklist.md](ux-checklist.md) and [spark.md](spark.md) first. If the request is about an existing screen, go to **Review**.

## Design

1. **Understand.** Write one sentence: who has which problem, and when. Say how the user manages today. If the value is weak, recommend not building it and offer something better.
2. **Look.** Take screenshots of the current screens on the emulator. Read `docs/design.md`, and reuse its patterns and words.
3. **Ask** only the questions that change the design. Recommend an answer for each.
4. **Explore.** When the layout is a real choice, compare two different directions: what each makes easy, and what it costs. Recommend one. Skip this for a small change.
5. **Mock up** the recommended direction in portrait with Spark's real values. Use real albums, including the longest title. Add landscape if the layout differs, and the hardest state: empty, error or offline.
6. **Criticise it yourself** with the checklist, and fix what fails before the user sees it.
7. **Present** the mockup, the main decision and its cost. Revise until the user approves.
8. **Save** the spec in `docs/design.md`: update the parts that change, and remove what is no longer true.

The spec contains:

- **Goal:** what the user can do, in one sentence, and the problem it solves.
- **Flow:** how the user arrives, the main action, and every way out.
- **Layout:** what comes first, in portrait, landscape and wide screens.
- **States:** loading, content, empty, error and offline, with the exact words shown. Include offline with nothing saved.
- **Interactions:** each action, its feedback, and how to undo it.
- **Components:** the Spark component for each part, and a reason for anything custom.
- **Accessibility:** what is read aloud, contrast, touch targets and large text.
- **Acceptance criteria:** statements `device-tester` can check, with numbers where possible.
- **Out of scope**

Do not write production code. Stop until the user approves.

## Review

Judge the running app, not the code or a mockup.

1. Read the screen's spec. Capture the screen in the conditions listed at the end of the checklist. Record each setting first, and restore it afterwards. Leave the user's emulator open, and never clear the app's data without asking.
2. Go through the checklist. Look at every screenshot, and measure sizes and contrast instead of guessing.
3. Report at most seven findings, most harmful first. For each: what the user experiences, the evidence, and the smallest fix.
   - **Blocks:** the user cannot finish, or loses something.
   - **Slows:** the user hesitates, makes errors or waits.
   - **Polish:** it only looks less good.
4. If a spec already accepts a weakness, say so instead of presenting it as new.
5. Name what already works and should stay. Say what you did not check.
6. Ask which findings to fix. Do not change code.

Separate facts from taste. "The label is cut off at 200% text" is a fact. "Blue would look better" is taste, so say so.
