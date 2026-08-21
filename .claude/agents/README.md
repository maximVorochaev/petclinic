# Custom subagents

One Markdown file per agent (e.g. `code-reviewer.md`). Each has YAML frontmatter
followed by the agent's system prompt.

```markdown
---
name: code-reviewer
description: Reviews changed Java code for bugs and Spring conventions.
tools: Read, Grep, Glob        # optional; omit to inherit all tools
model: sonnet                  # optional
---

You are a senior Java/Spring reviewer for the petclinic services.
Focus on the DTO boundary, MapStruct mappers, and transaction usage.
```

Invoke with the Agent tool or let Claude delegate automatically based on `description`.
