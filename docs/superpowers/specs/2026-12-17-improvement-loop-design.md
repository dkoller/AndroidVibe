# Improvement loop ("RSI") for AndroidVibe (design)

## Intent
The owner wants AndroidVibe to keep improving on its own. Claude cannot see the phone, so the owner's reports
from the phone are the main input; the loop works through them (and known small issues) without being steered.

## Goals
- In the app: a "Report a problem" button on every lab screen opening a pre-filled GitHub issue
  (screen, Android version, phone model, build number) in the browser.
- Backlog = open GitHub issues in dkoller/AndroidVibe. Known small issues from the reviews become issues.
- A nightly scheduled task: pick the most important open issue(s), fix test-first, build on GitHub, independent
  review, merge to main and publish only if green and the review finds nothing serious; comment on and close the
  issue; morning push summary with what changed and the APK link.

## Limits (anti-goals: churn, surprise changes, scope creep)
- At most 3 fixes per night.
- Never adds permissions, features or libraries on its own: such issues get the `needs-owner` label and a question.
- A fix that fails twice: stop, label `needs-owner`, explain in the issue.
- Issues labelled `needs-owner` are skipped until the owner answers.

## Approaches
- Picked: GitHub issues as backlog + nightly scheduled task (owner approved the whole design).
- Considered: loop without owner input (only code polish) — rejected, can't see real problems on the phone.

## My calls
- Rules live in `docs/LOOP.md` so the nightly run (a fresh session) and the owner read the same thing.
- Labels: `from-app` (reported in the app), `known-issue` (from reviews), `needs-owner`, `loop-done`.
- Priority: crashes/blockers > from-app > known-issue; oldest first within a group.
