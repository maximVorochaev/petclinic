# `.claude/` — Claude Code project configuration

This directory holds project-scoped configuration for [Claude Code](https://claude.ai/code).
Everything here (except `settings.local.json`) is meant to be committed and shared with the team.

## Layout

| Path                   | Purpose |
|------------------------|---------|
| `settings.json`        | Team-shared settings: permissions, hooks, env. Checked into git. |
| `settings.local.json`  | Personal overrides. **Git-ignored** — do not commit. |
| `agents/`              | Custom subagents (`*.md` with YAML frontmatter). |
| `commands/`            | Custom slash commands (`*.md`, invoked as `/name`). |
| `skills/`              | Project skills — each in its own folder with a `SKILL.md`. |
| `hooks/`               | Scripts triggered by tool events (referenced from `settings.json`). |

See each subfolder's `README.md` for the exact file format, and the docs at
https://docs.claude.com/en/docs/claude-code for details.
