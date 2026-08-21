# Hooks

Scripts run automatically on tool events (e.g. `PreToolUse`, `PostToolUse`,
`Stop`). Put executable scripts here and reference them from the `hooks` block
in `../settings.json`.

Example wiring in `settings.json` — format Java after every edit:

```json
{
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Edit|Write",
        "hooks": [
          { "type": "command", "command": ".claude/hooks/format.sh" }
        ]
      }
    ]
  }
}
```
