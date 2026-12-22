# Code Generation Rules

## Scope
- Change only what the task names. If a fix needs more than 30 changed lines, stop and ask first.
- Touch at most 1-2 files per task. Never create new files unless I ask.
- Do not refactor, rename, reformat, or "improve" code I didn't mention.

## Style
- Write the simplest code that works. No new abstractions, helpers, hooks, or wrapper components unless I ask.
- Do not add dependencies. Use what is already in package.json.
- Match the existing patterns in the file, even if you'd do it differently.
- No comments unless the logic is non-obvious. No docstring blocks.

## Edits
- Use targeted edits/diffs. Never rewrite or re-output a whole file.
- Do not add error handling, loading states, or types beyond what the task needs.

## Process
- If the task is ambiguous, ask one question instead of guessing and building big.
- Before a large change, show a 3-line plan and wait for my OK.

## Replies
- Max 3 sentences after the change. No summaries of what the diff already shows.