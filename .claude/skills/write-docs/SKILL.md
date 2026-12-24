---
name: write-docs
description: Record architecture decisions and keep the README, architecture document and roadmap accurate. Use after a lasting technical choice, when a feature is finished, or before submission.
---

# Write project documentation

Check every statement against the code before writing it. Never describe planned work as finished.

## Decision record

Create one file per lasting decision: `docs/adr/NNNN-short-title.md`, under one page.

```markdown
# NNNN. Title

Status: accepted, YYYY-MM-DD

## Context
What forces the choice.

## Decision
What we chose.

## Alternatives
What else we considered, and why not.

## Consequences
What improves, what it costs, and when to revisit it.
```

Write the real reason. If you do not know why something was chosen, ask the user.

## Other documents

- **`README.md`:** what the app does today, how to run it, modules, main choices, status. `README.fr.md` is its French version: change both together.
- **`docs/architecture.md`:** module and data-flow diagrams in Mermaid, patterns, libraries, links to the decision records.
- **`docs/roadmap.md`:** next steps in order, each with its value, rough size and risk.

Use plain English and short sentences. The user must be able to defend every line in an interview.
