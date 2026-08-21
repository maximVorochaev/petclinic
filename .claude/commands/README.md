# Custom slash commands

One Markdown file per command; the filename is the command name
(`build.md` → `/build`). The file body is the prompt sent to Claude, with
`$ARGUMENTS` (or `$1`, `$2`, …) substituted from what the user types.

```markdown
---
description: Build a single service and run its tests.
argument-hint: <module>
---

Run `mvn -pl services/$1 test` and report failures concisely.
```

Subfolders namespace commands: `commands/db/migrate.md` → `/db:migrate`.
