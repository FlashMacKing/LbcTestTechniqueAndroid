---
name: fix-bug
description: Fix a bug by reproducing it, proving it with a failing test, and correcting the cause. Use for any crash, wrong behaviour or broken build.
---

# Fix a bug

1. **Reproduce:** get the real error, log or behaviour. If you cannot, say so and ask for details.
2. **Find the cause:** trace it to a specific line. Do not stop at the symptom.
3. **Prove it:** write a test that fails because of the bug. If a unit test cannot show it, write down the exact device steps instead.
4. **Fix:** make the smallest change that corrects the cause.
5. **Confirm:** run the new test, then `verify-android`.
6. **Search:** look for the same mistake elsewhere.
7. **Commit** on a `fix/` branch. Explain the cause in the message, not only the change.

Never weaken or delete a test to make it pass. Report the cause, the fix and the proof.
