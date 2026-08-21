# Project skills

Each skill lives in its own folder containing a `SKILL.md` (plus any scripts or
resources it needs). Claude loads a skill when the task matches its `description`.

```
skills/
└── new-service/
    ├── SKILL.md          # required: frontmatter + instructions
    └── template/         # optional supporting files
```

`SKILL.md` frontmatter:

```markdown
---
name: new-service
description: Scaffold a new petclinic microservice mirroring petclinic-vet.
---

Steps to create a new service module under services/ ...
```
