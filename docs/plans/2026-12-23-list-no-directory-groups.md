# Feature: the list drops the directory groups, every row says its directory

> Issue #151, which replaces #150. The owner decided the change in the
> core repository on 2026-12-22 (notmarkopadjen/muxway#511, §1.3 of
> `docs/ui-guideline.md`) and gave the go-ahead for this client's issue
> on 2026-12-23. The plan is committed with the code it describes; the
> owner reviews it with the pull request.

## 1. Goal

Since the second parity round the phone's list gathers a host's panes
into one group per directory: a heading per directory, a group of one
with its heading inline, the panes without a directory under
`─ no directory ─`. On a real listing a row under a heading said no
path while a directory with one pane said it inline, and a window's
panes were torn apart by the directories they stand in. The core took
the groups back: the list is in the listing's order and every row says
its own directory. This change does the same here.

Out of scope: a session line and a window row (the tmux tree is the
web's, §1.3's last paragraph; a row's place says both here) and a
filter, which this client's list does not have, so *the filter also
reads the directory* has nothing to change.

## 2. Design

`protocol/.../Projects.kt` loses `of` and `Project` and gains what the
row needs, where the JVM suite holds it:

- `windows(panes)`: one host's panes by window, in the listing's order.
- `column(panes, narrow)`: the width of the host's directory column in
  characters, its longest shortened path, capped at 36, and at 14 for
  the narrow form; 0 where no pane has a directory.
- `cell(cwd, width, narrow)`: the row's cell, exactly that wide: padded,
  or cut with `…`; spaces for a pane with none; a control character in
  a path drawn as `?` so a row stays one line.
- `short(path, segments)` is unchanged: `~` for a home of the usual
  shape, the last three segments, the last one for the narrow form.

`PanesScreen` draws, inside a host panel, window after window: the rows
(the talk frames now inside the window, as the feature page always
said), then `│  + pane` once when one of the window's panes is
writable. A row is

```
▌ ~/…/muxway * ⟳ fixing the build  work/0.0  working
▌ ~/…/app    * claude              work/0.2  waiting
│              bash                work/1.0
```

the mark and the directory in the directory's colour (the row's ground
when the row is picked), a faint `│` and an empty cell for a pane with
none. The type is monospace, so a padded cell is a column. *Narrow* is
a screen under 600 dp wide: a phone holds the last segment, a tablet or
an unfolded screen the last three. A directory pinned to *no colour*
keeps a dim `▌` and its path in the row's ink.

The pick of a directory's colour moves from the heading to the row: a
hold on the mark and the directory opens it (the hold anywhere else on
the row still picks the pane, and so does this one where the hub keeps
no pins). The pin names the path, so every row of the directory takes
it. `ProjectHeading` and the inline heading are deleted.

```mermaid
flowchart TD
    L[listing of one host] --> W[Projects.windows: by window, listing order]
    L --> C[Projects.column: width of the directory column]
    W --> R[a row per pane: mark, Projects.cell, write mark, name, place, word]
    C --> R
    W --> N[+ pane once per window with a writable pane]
    R -- hold on mark and directory --> P[colour pick: PUT /v1/colours for that path]
```

## 3. Protocol and API changes

None. The same `cwd` of `GET /v1/panes` and the same `GET`/`PUT
/v1/colours`.

## 4. Security analysis

- Nothing new is asked of the hub and no grant changes. The directory
  was already drawn (as a heading) for the panes whose listing carries
  `cwd`, which is a writer's; a reader's list has no column.
- `cwd` is text from the host: it is drawn as plain text, one line, cut
  to the column, control characters replaced; it is never parsed or
  sent anywhere but as the key of the owner's own pick, which
  `Colours.validPath` and the hub check as before.
- Nothing is logged. No new dependency.

## 5. Privacy check

Fixtures and sketches use `alice-laptop` and `/home/alice/src/...`. No
real host, path or person; no screenshot is committed.

## 6. Test plan

| # | Test | Kind | Expected |
|---|------|------|----------|
| 1 | a directory with a line break or an escape in its name | unit (security: injection through a path) | the cell is one line, the column's width, the characters replaced |
| 2 | the column of a host: longest path, both forms, the caps, a cut counted in characters | unit | widths and cells as the guideline says; no column where no pane has a directory |
| 3 | a window once with all its panes whatever their directories | unit | the listing's order, by window |
| 4 | a directory shortened, the narrow form too | unit | `~/src/muxway`, `~/…/muxway` |
| 5 | `FlowTest`: the list has a directory on a row and no `no-directory` group; a hold on a row's directory opens the pick and a pick moves the mark; screenshot `directory-pinned` | UI | compiled here; run where a device is |
| 6 | the end-to-end suite of the colours (`GET`/`PUT /v1/colours`, a reader told no directory) | e2e, e2e-security | unchanged and green |

## 7. Documentation

`docs/features/panes.md` (the sketch, the row, the directory, the pick,
`+ pane`), `docs/testing.md` (what `RoundTwo` holds).

## 8. Implementation steps

1. `Projects`: the column, the cell, the windows; the unit tests.
2. `PanesScreen`: the row and the list without groups; `FlowTest`.
3. Docs and this plan.

---

## Review (after implementation)

- [x] Diff matches the plan, deviations explained here: none
- [x] Security rules (AGENTS.md section 2) hold
- [x] Privacy check passed: `scripts/prepush-check.sh` clean and diff read
- [x] Docs and diagrams updated

## Test run

The JVM suite (unit and end-to-end) ran locally with `MUXWAY_UI=0`; the
device run of `FlowTest` was skipped, there being no device, and is
compiled only. The pull request's run is the record.
