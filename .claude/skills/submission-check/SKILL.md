---
name: submission-check
description: Compare the repository with every assignment requirement and rejection rule, with evidence. Use before submitting the test, or to see what is still missing.
---

# Check the submission

Do not fix anything during the check. Judge `main` as it is on GitHub, because only that branch is reviewed.

1. Read `docs/ASSIGNMENT.md` and list every requirement.
2. Clone `origin` into a new temporary folder, then run `verify-android` there.
3. For each requirement, report **met**, **partly met** or **missing**, with evidence: a file, a test or a device result.

Rejection rules come first:

- Unit tests exist, run and check real behaviour.
- The app starts and does not crash, in debug and release.
- Rotation keeps state on every screen.
- The choices are justified in writing.

Then check:

- Data and favourites are available offline after a restart.
- The detail screen shows the chosen album.
- `minSdk` is 24, and the tools match the latest stable Android Studio. Look this up; do not rely on memory.
- Each UI feature has screenshots in `docs/screenshots/`.
- The README matches the code, and its commands work.
- No secrets, work email addresses or local files are in the repository.
- The repository is public and CI is green on `main`.

End with a clear verdict, ready or not ready, and the missing items in order of importance.
