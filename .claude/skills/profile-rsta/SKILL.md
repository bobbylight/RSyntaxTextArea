---
name: profile-rsta
description: Profile RSyntaxTextArea versions side by side in a real window and analyze the results. Use when the user asks to profile, benchmark or compare the performance of RSTA versions, git refs, branches or PRs on one or more JDKs, e.g. "profile RSTA 3.6.0 and 4.0.2 on JDK 25" or "compare master and this branch on JDK 21 and 25".
argument-hint: "[RSTA versions/refs] on [JDK versions], e.g. '3.6.0 and 4.0.2 on JDK 25'"
---

# Profile RSyntaxTextArea versions

Runs one benchmark, `ProfileBench.java`, against each RSTA version on each JDK. It runs
in a **real window**, not headless: each operation is timed on the EDT together with Swing
laying out and painting what it changed. It then writes one side-by-side markdown table.
The benchmark uses only API available since RSTA 3.5, so the same source profiles any
version from 3.5 on.

## 1. Work out the inputs

From the request, list:
- **RSTA specs**:
  - a released version, like `3.6.0` or `4.0.2`;
  - a git ref, like `master` or a commit;
  - `dir:/path` for a checkout built as it is, uncommitted changes included. Use this
    for "this branch" or a worktree.

  Only explicit versions are supported. If the user describes one indirectly, for example
  "the version some app bundles", ask them which RSTA version or git ref they mean.

  Give a spec a short label with `LABEL=SPEC`, e.g. `pr818=dir:/Users/me/wt/pr818`.
- **JDKs**: major versions, e.g. `25`, `21`. Check that they're installed with
  `/usr/libexec/java_home -V`. If one is missing, say so and continue with the rest.
- **Line heights** (optional): to profile a spec with taller lines, pass
  `--line-height LABEL=N`, e.g. `--line-height master_lh14=1.4`. This needs an RSTA
  version with configurable line heights (#160). To compare line heights for one
  version, give it two labels, e.g. `--rsta master=master --rsta master_lh14=master`.

## 2. Tell the user, then run it in the background

A window opens and closes on their screen, once per scenario group, for every
version × JDK. It runs about 1–3 minutes per combination, plus build time for git refs.
Tell them how long to expect, and that they shouldn't use the window or let other heavy
work run meanwhile. The script keeps the Mac awake with `caffeinate`.

Run it with `run_in_background: true`. It often takes longer than a foreground command
is allowed to:

```bash
.claude/skills/profile-rsta/profile.sh --out <scratchpad>/rsta-profile-<timestamp> \
    --jdk 25 [--jdk 21] --rsta 3.6.0 --rsta 4.0.2 [--rsta label=dir:/path] \
    [--line-height label=1.4]
```

Use `--quick` (3 runs and a 2 s budget per scenario) only to check that the setup
works, never for numbers you report.

## 3. Read the report, not the raw files

When the task completes, read `<out>/report.md`. That's the only file you normally need.
Read a `<out>/logs/*.log` only if the report lists problems or a column is missing.
Don't read the `.tsv` files or the corpus. They're large, and the report already has
everything in them.

## 4. Write the analysis

Give the user:
1. **The table** from `report.md`, as is. Values are median milliseconds per operation.
   † means the scenario ran out of its time budget, so it has fewer runs. Treat those as
   rough, and as a lower bound when only one run completed.
2. **A short summary** of what differs between the columns:
   - Call a difference real only if it's more than ~20% **and** more than ~2 ms.
     Smaller differences are noise in a real-window run.
   - Group the findings by area:
     - **Unwrapped editing:** `java.nowrap.*`, related to the longest-line cache in #810.
     - **Text measuring:** clicks, `modelToView()` and caret moves, related to #814.
     - **Long tokens:** `sql40k` (wrap off, #815) and `token100k` (wrap on).
     - **Wrapped caret up/down:** `*.wrap.updown`, related to #818.
     - **Wrapped repaints:** `*.wrap.leftright`, `scroll` and `type`.
     - **Code folding:** `java.wrap.folding.*` (line positions with wrap on, #822),
       and `*.collapsed.*` and `bigfold.*` (skipping hidden lines).
   - Flag any **regression**: an older version beating a newer one on a scenario.
3. **Caveats** that apply. For example: one machine, the default font, ligature runs
   limited by the time budget, JIT warmup in the `settext` scenarios, and that
   real-window numbers include on-screen drawing.

Don't publish or share the report unless the user asks.

## Scenarios

| Group | What's timed |
|---|---|
| Java, 100K lines, wrap off | `setText()` + first paint; delete a char on the 420-char longest line; split and rejoin the longest line; delete and re-insert it; type and delete on another line; 100 clicks; caret ↓↑ and →← |
| Same, wrap on | `setText()` + first paint; 100 `modelToView()` calls; type and delete; anti-aliasing off and on |
| Same, wrap and code folding on | `setText()` + first paint; with the caret near the end, type and delete; 100 clicks |
| Same, all top-level folds collapsed, wrap off and on | caret ↓↑ from the middle fold |
| 3K-line collapsed fold (generated text), wrap off and on | caret ↑ past it, then ↓ |
| 100K-char plain line, wrap on | caret ↓↑ and →←; scroll 40 px; type and delete |
| 100K-char token (no spaces), wrap on | caret ↓↑ and →←; scroll 40 px; type and delete; 100 clicks |
| 15K-char plain line, wrap on | caret ↓↑ |
| Same, kerning + ligatures | caret ↓↑ and →←; scroll; type and delete |
| 100K-char plain line, wrap off | caret →←; End/Home; type and delete near the end |
| 40K-char SQL string literal (one token) | 10 clicks near its end |

The Java corpus is this repo's own `src/main/java` as of the 4.1.0 tag, concatenated and
repeated to 100K lines. Lines are capped at 300 chars, and line 50,000 is a 420-char comment,
so that's the longest line.

The corpus is pinned (`CORPUS_REF` in `profile.sh`) so that numbers from different days are
comparable. Results depend on the text: the collapsed-fold caret scenario went from 14 to 148 ms
only because the sources it used had changed. Runs before the corpus was pinned used whatever
sources were checked out, so don't compare their numbers with newer ones.

To add a scenario, add a `measure(...)` call to `ProfileBench.java`. Use only API from
RSTA 3.5 or earlier, and keep each one bounded by the per-scenario budget. Then update the
table above.
