# refineid/java

Dormant Java repository.

## Rules

- **Gates & worktrees:** follow
  [working-method.md](https://github.com/refineid/core/blob/main/Documentation/policy/working-method.md#commits-branching-and-integration)
  for direct commits to a clean, fast-forwarded `main` vs. worktrees
  under `../wt/java-<topic>` on `<topic>` (never under `/tmp`). Never
  `--no-verify` or weaken checks.
- **Security & hygiene floors:** PIN1, PIN2, PUK, and CAN never travel
  over any network and are never logged or formatted (including
  candidate lengths). Never put credentials, personal data, device IDs,
  private paths, or private repo names in commits, PRs, issues, logs,
  screenshots, or fixtures. No embargo policy except unfixed exploit
  detail (tell the owner privately).
- **Issues with judgment:** only the front agent (or single agent)
  writes to the issue tracker; filing is a judgment call, not a reflex
  (search open issues first; discuss ambiguous findings with the owner,
  or file clear out-of-scope defects directly).
- **No backwards compatibility:** delete replaced code/APIs/scripts and
  update callers in the same change. Comments describe present behavior
  only.
- **Commits & integration:** small focused commits once checks pass;
  push directly for trivial changes or open a PR from a worktree,
  squash-merge into `main` once checks and required review pass, then
  fast-forward clean `main` and remove the worktree/branch.

## Review

Follow
[working-method.md](https://github.com/refineid/core/blob/main/Documentation/policy/working-method.md#review)
and
[Core's review procedure](https://github.com/refineid/core/blob/main/.agents/skills/deep-code-review/SKILL.md):
self-review directly verifiable routine maintenance (include
`Self-reviewed:` in the squash body), use focused review for bounded
questions, and use deep review for semantic changes to credentials,
trust, crypto, signing, security boundaries, release integrity, or agent
authority.
