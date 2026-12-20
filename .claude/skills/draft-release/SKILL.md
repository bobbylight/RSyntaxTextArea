---
name: draft-release
description: Draft GitHub release notes (markdown) for a new RSyntaxTextArea version and create them as a *draft* GitHub release. Use when the user asks to draft, write or prepare release notes or a GitHub release for RSTA. Never publishes the release.
argument-hint: "[overrides, e.g. 'ignore SNAPSHOT', 'no tag yet', 'skip build', 'version 4.0.3']"
---

# Draft an RSyntaxTextArea release

Produce release notes in the same format as the recent releases at
https://github.com/bobbylight/RSyntaxTextArea/releases (4.0.0 and later), and create a
**draft** GitHub release with them.

**Hard rule: only ever create or edit *draft* releases. Never publish one** — never pass
`--draft=false`, never `gh release edit --draft=false`, never PATCH `draft: false` through
the API, never use `--latest`. If the user asks you to publish, tell them to click
"Publish release" on GitHub themselves.

## Overrides

The user may relax preconditions in their request or in `$ARGUMENTS`, for example:

- "ignore that we're on a SNAPSHOT build" → skip check 1; use the version with `-SNAPSHOT`
  stripped (e.g. `4.0.3-SNAPSHOT` → `4.0.3`) unless they name a version.
- "I haven't created the tag yet" / "no tag is OK" → skip check 3; compare against `HEAD`.
- "skip the build" → skip check 2.
- "version X.Y.Z" → use that as the new version.

Only skip what they said to skip. Mention every skipped check in the final summary.

## 1. Preconditions

Stop at the first failure (unless overridden) and tell the user what failed.

1. **Release version.** Read `version=` from `gradle.properties`. It must not end in
   `-SNAPSHOT`. Call it `NEW` (e.g. `4.0.3`).
2. **Build passes.** JDK 25 or later is required: check `java --version`; if it is older,
   look for a JDK 25+ in the usual places (on macOS `/usr/libexec/java_home -v 25`,
   `~/Library/Java/JavaVirtualMachines`, SDKMAN `~/.sdkman/candidates/java`) and set
   `JAVA_HOME` for the build. Run `./gradlew clean build` (timeout ~10 min). It must
   succeed. javac warnings are fine; checkstyle, SpotBugs, test or compile failures are not.
   Do **not** try to fix failures — this skill only drafts notes. Report them and stop.
3. **Tag exists.** `git fetch --tags --quiet` then `git rev-parse -q --verify "refs/tags/NEW"`.
   The tag has no leading `v` (e.g. `4.0.3`). Also confirm it is on GitHub:
   `git ls-remote --tags origin "refs/tags/NEW"`. If the tag exists locally but not on the
   remote, stop and say so (the draft would attach to a tag GitHub doesn't have).
   If the tag doesn't point at `HEAD`, mention it, but continue — the tag is what matters.
4. **No existing release.** `gh release view NEW --json isDraft,url` — if a published
   release already exists for `NEW`, stop. If a *draft* exists, ask the user whether to
   overwrite its notes (`gh release edit NEW --notes-file ...`, still draft) or stop.

Determine `PREV`, the previous release tag: the highest version tag lower than `NEW`, from
`git tag --sort=-v:refname` (ignore anything that isn't a plain `X.Y.Z` tag). Sanity-check
it against `gh release list --limit 5`.

Let `END` = `NEW` if the tag exists, otherwise `HEAD`.

## 2. Gather the changes

1. List commits: `git log --format='%H %s' PREV..END`.
2. Map each commit to its PR. Many commits on `master` don't carry `(#NNN)` in the subject,
   so use the API instead of parsing subjects:
   `gh api repos/bobbylight/RSyntaxTextArea/commits/<sha>/pulls -q '.[].number'`.
   Collect the unique PR numbers. Commits with no PR are direct pushes; keep them as
   candidates too (reference them by short SHA if you mention them).
3. For each PR:
   `gh pr view N --json number,title,author,labels,body,closingIssuesReferences,url,mergedAt`
4. For each closing issue: `gh issue view M --json author,title` — the reporter.
5. Read the PR bodies (and the diffs, `gh pr diff N`, when the body is thin) to understand
   what changed for **users of the library**.

Read `README.md`/`CHANGELOG` only if needed for context; don't guess at behavior.

## 3. Decide what goes in Highlights

Highlights are the "bigger", user-visible changes. Usually include:
- bug fixes users would notice (exceptions, rendering glitches, memory leaks, wrong highlighting)
- new features, new languages, new public API
- noticeable performance improvements
- changes to the minimum JRE, notable API changes or deprecations, breaking changes

Usually leave out (the Full Changelog link covers them): dependency bumps, CI/build-only
changes, test-only changes, internal refactors, code style, docs typos. Group closely
related PRs into one highlight when they are really one change (e.g. several perf PRs for
word wrap). Order: breaking/major changes first, then features, then fixes, then smaller
tooling/API items — or just most-impactful first.

If you're unsure whether something deserves a highlight, include it and say so in your
summary so the user can cut it.

## 4. Write the markdown

Template (match it exactly, including the blank lines):

```markdown
Precompiled jars are available in Maven Central (`com.fifesoft:rsyntaxtextarea:NEW`). <One or two sentences about the release.>

## Highlights

### <emoji> <Very short title> (#PR) (@author)

<Short description.>

### <emoji> <Very short title> (#PR, #PR2)

<Short description.>

**Full Changelog**: https://github.com/bobbylight/RSyntaxTextArea/compare/PREV...NEW
```

### Intro sentences

The first line is always the Maven Central sentence above, followed on the **same line** by
one or two sentences summarizing the release. Examples of the tone:
- "This release is minor bugfixes."
- "This release adds syntax highlighting and code folding for Foobar."
- "This release fixes a major performance issue when doing X, and it's recommended to update as soon as possible."
- "This release includes several smaller performance improvements."
- "This is a major release that bumps the minimum JRE requirement to 11 to take advantage of HiDPI APIs."

### Highlight headings

`### <emoji> <title> (<refs>) (<author>)`

- **Emoji**: 🐞 bug fix, 🎁 new feature, 🔧 tooling, build or API change. 🔧 vs 🎁 is a
  judgment call (e.g. "`.env` files recognized by `FileTypeUtil`" was 🔧; a new language or
  a new user-facing option is 🎁). Performance improvements are usually 🔧, or 🐞 if they
  fix a serious regression.
- **Title**: very short, in sentence case, backticks for code identifiers.
- **Refs**: `#NNN` for the PR that made the change (GitHub auto-links these in releases).
  Use the **fixing PR only** — don't also list the issue it closes. List several PRs
  (`(#801, #803)`) only when several PRs genuinely make up the change. If there was no PR,
  use the short commit SHA.
- **Author**: `(@login)` of the PR author — **only if it isn't `bobbylight`**. Never tag
  bobbylight. Omit the author parentheses entirely for bobbylight's PRs. Ignore bot authors
  (dependabot etc.) and Claude/Copilot co-authors.
- If the bug was reported in an issue by someone other than bobbylight and the PR author,
  end the description with "Thanks to @reporter for the bug report!" (or "...for the
  suggestion!" for feature requests).

### Highlight descriptions

One sentence, a few sentences, or a short bulleted/numbered list. Explain the user-facing
effect: what was wrong / what's new, and what the API is if it's new (e.g. "Clients can now
call `setEolMarker(String)`..."). Keep it short. No implementation detail unless it helps a
library user.

### Screenshots

If a highlight is visual (rendering, highlighting colors, folding, gutter, new language):

1. Look for images in the PR body (and the closing issue): `<img ...>` tags or
   `![...](https://github.com/user-attachments/...)` links, usually under a "Screenshots"
   heading. Reuse those exact URLs.
2. Prefer a two-column Before/After table, headers in bold in the first row:

   ```markdown
   | **Before** | **After** |
   | --- | --- |
   | <img width="..." alt="before" src="https://github.com/user-attachments/assets/..." /> | <img width="..." alt="after" src="https://github.com/user-attachments/assets/..." /> |
   ```

   If there's only a single image (e.g. a new language), use a one-column table with a bold
   descriptive header, like `| **.env syntax highlighting and code folding** |`.
3. If no screenshots exist, you may try to make them (e.g. run the demo app
   `RSyntaxTextAreaDemo` before/after the change and capture the window), but only if it's
   quick. Local images can't be uploaded through the API, so save them under
   `build/release-notes/` and tell the user to drag them in.
4. Otherwise leave an empty table for the user to fill in:

   ```markdown
   | **Before** | **After** |
   | --- | --- |
   | <!-- before screenshot --> | <!-- after screenshot --> |
   ```

### New Contributors (optional)

If any highlighted (or other merged) PR in this range is by someone whose **first** merged
PR to this repo is in this range, add before the Full Changelog line:

```markdown
## New Contributors
* @login
```

Check with
`gh search prs --repo bobbylight/RSyntaxTextArea --author LOGIN --merged --json number,closedAt --limit 100`
and see whether any were merged before `PREV`'s tag date. Skip bots and bobbylight.

### Full Changelog

Always last: `**Full Changelog**: https://github.com/bobbylight/RSyntaxTextArea/compare/PREV...NEW`
(use `NEW` even if the tag doesn't exist yet).

## 5. Save, create the draft, report

1. Write the notes to `build/release-notes/NEW.md` (create the directory; `build/` is
   git-ignored).
2. Create the draft release (title is just the version, like past releases):
   - Tag exists: `gh release create NEW --draft --verify-tag --title NEW --notes-file build/release-notes/NEW.md`
   - Tag missing (user said that's OK): `gh release create NEW --draft --target <current branch> --title NEW --notes-file build/release-notes/NEW.md`
     — GitHub only creates the tag when the draft is published; warn the user to create
     the real tag first, or check the target before publishing.
   - Draft already exists and the user agreed to overwrite:
     `gh release edit NEW --notes-file build/release-notes/NEW.md` (do not touch `--draft`).
   If `gh` fails (auth, network), don't retry repeatedly — print the markdown and the
   command so the user can run it.
3. Verify it's a draft: `gh release view NEW --json isDraft,url` must show `isDraft: true`.
   Do this **after the last create/edit** of the release: every `gh release edit` on a
   draft regenerates its `untagged-<hash>` slug, so a URL fetched earlier goes stale.
4. Report to the user:
   - the draft release's **edit** URL: take the `url` from step 3 and replace `/releases/tag/`
     with `/releases/edit/` (e.g. `.../releases/edit/untagged-af509ce975b46ef9f518`). The
     `/tag/` form isn't the right link for a draft.
   - the full markdown (so they can review it in the console)
   - which checks were skipped by override, and any warnings (tag not at HEAD, etc.)
   - highlights you were unsure about, PRs you left out, and any empty screenshot tables
     they need to fill in
