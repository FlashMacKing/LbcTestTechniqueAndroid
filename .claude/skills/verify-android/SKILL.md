---
name: verify-android
description: Build the app, run all unit tests, lint and the coverage check, then report the real results. Use after code changes and before any review, commit of finished work, push or merge.
---

# Verify the project

Run one Gradle command, so that independent tasks run in parallel and reuse the cache:

```bash
./gradlew :app:assembleDebug testDebugUnitTest :domain:test lintDebug :koverLogLogic :koverVerifyLogic --continue
```

Add `:app:assembleRelease` when build files, dependencies, JSON models or navigation routes changed. That build is minified, and can fail when the debug build does not.

It can take several minutes after dependency changes, so allow a long timeout.

Then check:

1. The command's exit code.
2. Test counts in `**/build/test-results/**/*.xml`. A task with no tests also passes, so confirm that the expected tests ran.
3. Lint errors in `**/build/reports/lint-results-debug.xml`.
4. The coverage percentage. Add useful tests to raise it. Never exclude a class only to pass.
5. Module boundaries. This must print nothing:

```bash
grep -rnE "fr\.leboncoin\.data|retrofit2|okhttp3" feature/*/src domain/src
```

Report build result, tests passed and failed, lint errors and new warnings, coverage, and boundary violations. Quote the first real error for a failure and fix it with `fix-bug`. If something was not run, say so. If Gradle fails strangely, check free disk space. If a file is locked on Windows, find the process that holds it, and stop it only if you started it.
