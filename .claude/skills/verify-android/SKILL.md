---
name: verify-android
description: Build the app, run all unit tests and run lint, then report the real results. Use after code changes and before any review, commit of finished work, push or merge.
---

# Verify the project

Run one Gradle command, so that independent tasks run in parallel and reuse the cache:

```bash
./gradlew :app:assembleDebug testDebugUnitTest :domain:test lintDebug --continue
```

It can take several minutes after dependency changes, so allow a long timeout.

Then check:

1. The command's exit code.
2. Test counts in `**/build/test-results/**/*.xml`. A task with no tests also passes, so confirm that the expected tests ran.
3. Lint errors in `**/build/reports/lint-results-debug.xml`.
4. Module boundaries. This must print nothing:

```bash
grep -rnE "fr\.leboncoin\.data|retrofit2|okhttp3" feature/*/src domain/src
```

Report build result, tests passed and failed, lint errors and new warnings, and boundary violations. Quote the first real error for a failure and fix it with `fix-bug`. If something was not run, say so. If Gradle fails strangely, check free disk space.
