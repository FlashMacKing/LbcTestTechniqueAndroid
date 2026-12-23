---
name: plan-feature
description: Turn an approved request into a short implementation plan with options, module changes and tests. Use before writing code for a feature or a large refactor.
---

# Plan a feature

1. Read `CLAUDE.md`, the design spec if there is one, and the code that will change.
2. State the acceptance criteria. Ask about anything that would change the plan.
3. For each real decision, compare two options at most, recommend one and state its cost.
4. Present the plan:
   - **Changes by module:** `:domain`, then `:data`, then `:feature:*`, then `:app`
   - **Contracts:** new models, repository functions and UI state
   - **Failure cases:** offline, empty, rotation, process death
   - **Tests:** each behaviour, and the layer that proves it
   - **Commits:** small steps that each build
   - **Out of scope:** what is left for later
5. Check new library versions against our Kotlin, Android Gradle plugin and SDK versions.

Prefer the smallest design that meets the criteria. Do not write code until the user approves. Then create the branch, and record lasting decisions with `write-docs`.
