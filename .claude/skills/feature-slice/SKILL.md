---
name: feature-slice
description: Build an approved feature one layer at a time, from domain to data to UI, with unit tests at each step. Use after plan-feature is approved.
---

# Build a feature

Confirm that the plan is approved and that you are on its branch, not on `main`.

1. **Domain:** add models and contracts. Keep them free of Android and library types.
2. **Data:** write repository tests with fakes, then storage, network and mappers. Test database queries against a real in-memory database.
3. **ViewModel:** write tests for every UI state and event, then the code. Use `MainDispatcherRule`.
4. **UI:** build the screen composable from plain state. Add a preview for each important state.
5. **App:** connect navigation and Hilt.

For each step, see the new test fail for the right reason, make it pass, tidy up, then commit.

Rules:

- Test behaviour, not private details. Prefer small fakes to mocks.
- If the plan turns out to be wrong, stop and tell the user what changed.
- Do not add work that is not in the plan. Note it for later.

Finish with `verify-android`.
