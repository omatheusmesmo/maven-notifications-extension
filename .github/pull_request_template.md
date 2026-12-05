<!--
CONTRIBUTION RULES (this block is invisible once rendered; keep it that way)

Pull request
- One pull request per issue, containing exactly one commit.
- Merge with rebase only, and only after CI is green on every Maven version.
- Reference the issue with "Closes #N", and only when every acceptance criterion is met.
- Title and commit subject follow Conventional Commits: feat, fix, docs, test, build, ci, chore, refactor.
- Everything is written in English.
- No tool or AI attribution anywhere: no "generated with" footers, co-author trailers or session links.

Design constraints
- Zero runtime dependencies. Maven and javax.inject stay "provided".
- No network calls and no telemetry.
- No file, network or process work inside build event callbacks.
- A notification problem never fails the build and is logged only at DEBUG.
- A successful build prints nothing from this extension.
- The same artifact must work on Maven 3.10 and Maven 4.

Code
- Prefer self-documenting code over inline comments.
- Tests cover behaviour and edge cases, not getters or delegation.
-->

## Summary

<!-- What changes and why, in one or two sentences. -->

## Changes

<!-- Bullet list of the relevant changes. -->

-

## Verification

<!-- How this was checked: commands run, scenarios covered, measured numbers. State anything left untested. -->

## Checklist

- [ ] Single commit following Conventional Commits
- [ ] `mvn verify` passes locally
- [ ] Tests cover the new behaviour
- [ ] Documentation updated when behaviour or configuration changed

<!-- Replace N with the issue number. -->
Closes #N
