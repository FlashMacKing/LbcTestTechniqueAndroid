# Project rules

Android app that lists albums from a JSON feed. The requirements are in `docs/ASSIGNMENT.md`.

## Modules

| Module | Holds | May depend on |
|---|---|---|
| `:app` | Startup, activities, navigation, analytics | every module |
| `:feature:*` | One screen each: composables and ViewModel | `:domain`, `:core:ui` |
| `:core:ui` | Composables shared by several features, no logic | nothing |
| `:data` | Repository implementation, network, storage | `:domain` |
| `:domain` | Models and repository contracts, pure Kotlin | nothing |

- A feature never imports `:data` or another feature.
- DTOs and database entities stay `internal` to `:data` and are mapped to domain models.
- Do not add a use case that only forwards a repository call.

## Code

- UI state is an immutable `StateFlow` owned by the ViewModel. Work runs in `viewModelScope`.
- Rethrow `CancellationException`. Never swallow another failure silently.
- A route composable gets the ViewModel; the screen composable takes plain state and callbacks.
- Use Spark components first. Justify any custom component in the design spec.
- User-visible text goes in string resources. Dependencies go in `gradle/libs.versions.toml`.
- Singletons hold the application context only.

## Workflow

- One branch per change: `feature/`, `fix/`, `refactor/`, `chore/` or `docs/`. Never commit to `main`.
- Small Conventional Commits. Never skip the commit hook.
- When the checks pass, push the branch. Give the user the link to open the pull request and a short description that follows `.github/pull_request_template.md`.
- The user opens and merges pull requests. Never merge into `main`.

| Change | Steps |
|---|---|
| UI feature | design-screen, plan-feature, feature-slice, verify-android, android-reviewer, device-tester, screenshot commit |
| Other feature | plan-feature, feature-slice, verify-android, android-reviewer, device-tester |
| Bug | fix-bug, verify-android, android-reviewer; device-tester if behaviour changes |
| Docs or cleanup | verify-android if code or build files changed |
| Before submission or release | production-checker, on the final commit |

The user approves the design and the plan. After that, continue until a check fails or the branch is ready.
`docs/design.md` describes the app as it is, not its history. A UI feature updates it, and ends with one commit of final screenshots in `docs/screenshots/`.

## Done means

- The acceptance criteria are met and new logic has unit tests.
- `verify-android` passes, including 85% coverage of logic, and its real output is reported.
- Review and device findings are fixed, or listed with a reason.
