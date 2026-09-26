---
name: dor
description: >
  Runs a Definition of Ready (DoR) check on a task before it's handed to an
  agent — verifies the task has an objective, scope/non-scope, constraints,
  relevant files or codebase areas, acceptance criteria, links to
  issue/project context, and any client restrictions on tools, integrations,
  or access scope stated as explicit constraints. Invoke explicitly with
  /dor, or trigger automatically whenever the user asks to check if a task
  or ticket is "ready for an agent," "ready to hand off," "agent-ready," or
  asks to run a DoR check, readiness check, or Definition of Ready review —
  on pasted task text or on a referenced Jira/tracker issue.
---

# DoR (Definition of Ready) Check

Checks a task description against a fixed readiness checklist before it goes
to an agent. Reports pass/fail per item. **Does not rewrite or fill in the
task** — the output is a gap report, not a draft. If the user wants the gaps
filled in, they'll ask separately; don't do it unprompted.

## Step 1: Get the task text

The task to check can come from two places — check the message that
triggered `/dor` first:

- **Pasted text.** If the user included task/ticket text directly in the
  message (after `/dor` or in the same turn), use that verbatim. This is
  the common case — no lookup needed.
- **Issue reference.** If the user instead gives a Jira key (e.g. `PROJ-123`)
  or a tracker URL, or says "check the ticket" / "check issue X":
  1. `tool_search` for `"jira issue"` to load the Atlassian Rovo tools if
     not already loaded.
  2. Call `getAccessibleAtlassianResources` to get the `cloudId` if you
     don't have it yet this session.
  3. Call `getJiraIssue` with the issue key to fetch summary, description,
     and any linked issues.
  4. Run the checklist against the issue's `description` field plus linked
     context (linked issues, Confluence pages if referenced) — treat the
     Jira description as the task text.
  - If neither a Jira connector nor pasted text is available, ask the user
    to paste the task or point you to the ticket — don't guess or fabricate
    ticket content.

If somehow both are present (pasted text AND a reference), ask which one to
check rather than picking one silently — they may not be describing the same
task.

## Step 2: Run the checklist

Check the task text against each item below. For each, mark:

- ✅ **Present** — the element is clearly there
- ⚠️ **Partial** — present but vague, incomplete, or would leave an agent
  guessing (e.g. "fix the bug" with no repro steps counts as partial
  objective, not a pass)
- ❌ **Missing** — not addressed at all

| # | Item | What counts as a pass |
|---|---|---|
| 1 | **Objective** | A single clear statement of what needs to be true when the task is done — not just a topic or area |
| 2 | **Scope and non-scope** | What's explicitly included, and at least one explicit statement of what's *out* of scope (not just scope by omission) |
| 3 | **Constraints** | Technical, process, or business constraints the agent must respect (e.g. "don't touch the auth module," "must run in the existing CI pipeline," deadline/performance limits) |
| 4 | **Relevant files or codebase areas** | Specific paths, modules, services, or repos named — not just "the backend" or "the app" |
| 5 | **Acceptance criteria** | Concrete, checkable conditions for done — tests passing, specific behavior, a reviewable output — not just "works correctly" |
| 6 | **Links to issue and project context** | A ticket link, PR link, design doc, or equivalent so the agent (or reviewer) can trace context, if such context exists for this task |
| 7 | **Client/tool restrictions** | If this task has any restriction on which tools, integrations, external services, or access scope the agent may use, it's stated explicitly as a constraint — not left implicit or assumed. If there are genuinely no such restrictions for this task, mark ✅ with a note that none apply, don't mark it missing by default |

Be strict, not generous — this check exists specifically because vague task
definitions produce worse agent output. If in doubt between ✅ and ⚠️, use ⚠️.

## Step 3: Report

Output format — checklist first, verdict last, nothing else:

```
## DoR Check

| # | Item | Status |
|---|---|---|
| 1 | Objective | ✅ / ⚠️ / ❌ |
| 2 | Scope and non-scope | ... |
| 3 | Constraints | ... |
| 4 | Relevant files/codebase areas | ... |
| 5 | Acceptance criteria | ... |
| 6 | Links to issue/project context | ... |
| 7 | Client/tool restrictions | ... |

**Gaps:**
- [item name]: [one-line explanation of what's missing or vague, specific
  enough that the task author knows exactly what to add]
  (omit this section entirely if there are no ⚠️/❌ items)

**Verdict:** Ready for agent handoff / Not ready — N item(s) need attention
```

Keep gap explanations short and actionable — point at what's missing, don't
lecture about why the checklist item matters in general.

## What not to do

- Don't draft the missing objective/scope/acceptance criteria yourself —
  flag it, don't fill it in, unless the user explicitly asks you to draft
  the missing sections in a follow-up.
- Don't pass an item just because *something* related is mentioned — check
  against the "what counts as a pass" column, not vibes.
- Don't fabricate a Jira issue's content if the fetch fails or the connector
  isn't available — surface the failure and ask for pasted text instead.
