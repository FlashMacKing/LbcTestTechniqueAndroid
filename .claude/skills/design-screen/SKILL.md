---
name: design-screen
description: Agree the design of a new or changed screen with the user and save a short spec, using the Spark library. Use before planning any feature that changes the UI.
---

# Design a screen

1. Read the request, `docs/ASSIGNMENT.md` and the existing screens. Check which Spark components really exist in the version we use.
2. Ask only the product questions that change the design. Recommend an answer for each.
3. Show a quick visual mockup in portrait, and in landscape when the layout differs.
4. Revise it with the user until they approve it.
5. Save the result to `docs/design/<feature>.md`.

The spec contains:

- **Goal:** what the user can do, in one sentence.
- **Layout:** portrait, landscape and wide screens.
- **States:** loading, content, empty, error and offline. Include offline with nothing saved.
- **Interactions:** tap, back, retry, and feedback for each action.
- **Components:** Spark component for each part; a reason for anything custom.
- **Accessibility:** labels, 48 dp touch targets, large text.
- **Acceptance criteria:** statements `device-tester` can check.

Do not write production code. Stop until the user approves.
