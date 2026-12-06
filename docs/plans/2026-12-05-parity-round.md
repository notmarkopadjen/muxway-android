# Feature: the December parity round

> One round over the open parity issues, as one pull request. This plan
> is committed with the code it describes, at the owner's word that the
> round be run; the owner reviews it with the pull request. Every choice
> an issue left *to decide here* is listed in section 2 with what was
> taken, so it can be turned down there.

## 1. Goal

The web client and the core moved in eleven ways this client has not
followed (issues 125 to 131 and 134 to 137). This round takes the ones
that are a reading of the protocol or a rule of the view, where the
JVM and end-to-end suites can hold them, and leaves the ones that are
paint or gestures on a phone's screen, which nobody can look at here:
the round was written without a device.

In scope:

| Issue | What is done |
|---|---|
| #134 colours | the formula and the table; the pinned map read from the hub (`GET /v1/colours`), for a writer, re-read on the `colours` event; the directory's mark `▌` on a row of the list, a tab, a chip of the minimised row and the left edge of a tile's header |
| #131 brief answers | the watch's texts carry `"brief": true` to a Claude Code pane on a host that lists `brief`, with a phone-side setting, on by default |
| #129 done | `done_at` read from the listing; *done* as a state of the lens, ranked under waiting and working; the check where the lens's mark already is (the list, the strip, a tile's header) |
| #135 size | *held* is the host's word (`"held": true` in a resize's answer), the comparison of sizes kept for an agent that does not say |
| #136 desk | a view in use is not moved by another client's desk for half a minute; zoom out leaves the parked panes parked |

Out of scope, each with its reason in section 2: #125, #126, #127,
#128, #130, #137; the list grouped by project and the pick of #134; the
tile's glow, the steps and the status cell of #129; the window fit for
some of a window's panes and the floor under the scaling of #135. #133
is another pull request's.

## 2. Design

### Colours (#134)

`protocol/Colours.kt` holds the table (twelve names, a dark and a paper
hue each), the formula (one trailing `/` removed unless the path is
`/`, FNV-1a 32 bit over the UTF-8 bytes, `hash mod 12`) and
`Colours.of(cwd, pins)`: the pin on the exact path, else the formula;
nothing for a pane without a directory or under a pin of `none`.

`Api.colours(etag)` reads the map. The app asks for it with the
listing, only on a hub where the token may write some pane (a reader
is told no `cwd` and would be answered `403 read_only`), keeps it in
memory beside the hub's panes with its `ETag`, and asks again when a
`colours` event arrives. `404` means a hub without the map: the formula
alone, and nothing is asked again. Nothing is written to preferences
or logs.

```mermaid
sequenceDiagram
    participant W as Web client
    participant H as Hub
    participant P as Phone
    P->>H: GET /v1/panes (cwd for a writer)
    P->>H: GET /v1/colours
    H-->>P: 200 {colours, rev}, ETag
    Note over P: ▌ in the pin's colour, else the formula's
    W->>H: PUT /v1/colours (a pin)
    H-->>P: event: colours
    P->>H: GET /v1/colours, If-None-Match
    H-->>P: 200 the new map
```

The mark is a `▌` in the colour, drawn as ink: before the write mark
of a row in the list, before a tab's name, before the name on a chip of
the minimised row, and a rule two pixels wide at the left edge of a
tile's header. A pane with no colour gets no mark and keeps its ink.

Left out of #134: **the list grouped by project** and **the pick**
(`PUT /v1/colours`). The grouping reorders the whole list (session
lines, window rows, `+ pane` under the first group that draws the
window) and the pick is a sheet opened from a group's heading; both are
screens to be looked at on a phone, and the issue's questions 1 and 2
are the owner's. `PUT` is not written into `Api` until the pick uses
it. Pins made on the web are honoured here already.

### Brief answers (#131)

`Json.text` and `Api.type` take `brief`; the body carries
`"brief": true` only then. `WatchGate.text` asks its caller whether the
pane takes a brief answer: the setting is on, the pane's host lists
`brief`, and the pane runs Claude Code as the lens names it
(`Lens.isClaude`). `AttentionService` keeps each hub's hosts beside its
panes for that. The Enter after the text and the reply menu's keys go
through `Api.key`, which has no such field. The phone's own line calls
`Api.type` without it.

A watch text is one request (it is refused past 4096 bytes), so *every
piece of it* is that one request.

The setting, *brief answers from the watch*, is a switch under the
watch's other switches, on by default, drawn only when some host of a
signed-in hub lists `brief`.

### Done (#129)

`Pane.doneAt` is the listing's `done_at` (0 when absent). `Lens.status`
gains `DONE`: a named harness, not parked, not waiting, not working,
with `doneAt > 0`. Its glyph is `✓`, its word `done`. `Mark` draws it as
the check in an outlined chip in the full ink, still (no pulse). The
watch's board counts it as quiet, so nothing buzzes and nothing is
added to the inbox, which lists attention alone.

Left out of #129: the status cell first in the header, the waiting
tile's glow, the steps among tiles and the header's order of giving up.
They are paint over several tiles, and stand on #127 and #128.

### Held is the host's word (#135)

`Resized.held` reads `"held": true`. The view keeps the last answer's
word on the pane's state; a tile says *held* when the host said so,
and otherwise by the comparison it makes today, which is what the
protocol asks of a client facing an agent that never sends the field.
The rule moves into `TileFit.heldSize` so a unit test holds it.

*An answer belongs to its ask* is already so here: a pane's fit is one
job, the next ask cancels it, and a cancelled job never applies its
answer; a change of the *text* setting changes the cells asked for and
so fits again. The plan changes nothing there.

Left out of #135: **some of a window's panes fitted as one** (the open
panes exact and the others in a stack of 20 columns) and **the floor
under the scaling**. The first rewrites how every window of the view is
laid out on the host and goes with the tile fit of #132, which is in
another pull request; the second is a drawing rule. Both need a screen.

### The desk (#136)

`Desks.holdMs(usedAt, now)` says how long another client's desk still
waits: half a minute from the last use, nothing once it has passed. The
view marks itself used on a key or text it sends, a change of the text
line, a tap that focuses a tile and every change of the arrangement
(the issue's recommended list; scrolling a pane's history sends nothing
and marks nothing). A `desk` event that arrives inside the half minute
is kept by the effect that follows it, which waits and then applies the
newest desk, validated then; a write of this client's in between makes
that desk older than the phone's own and it is not applied.

```mermaid
stateDiagram-v2
    [*] --> Quiet
    Quiet --> Used: key, text, tap, arrangement
    Used --> Used: again (the half minute starts over)
    Used --> Quiet: 30 s without one
    Quiet --> Quiet: desk event, applied within a second
    Used --> Used: desk event, kept (the newest only)
    note right of Quiet: a kept desk is applied on arrival here, unless this client wrote since
```

Zoom out: checked first, as the issue asks. `zoomOut` opened the
window's panes from the listing without leaving the parked ones out;
it now does, the pane zoomed from excepted, and a window whose other
panes are all parked stays on the pane alone (the issue's
recommendation 2).

### Choices taken where an issue left one

| Issue | Question | Taken |
|---|---|---|
| #134 | 3, the order | this first; #125, #127, #128 paint what it works out |
| #136 | 1, what counts as use | the issue's list; scrolling history does not |
| #136 | 2, every other pane parked | zoom out stays on the pane alone |

### Left out whole

| Issue | Why |
|---|---|
| #125 status cards | questions 2 to 4 (the even split on a portrait screen, adding instead of replacing, where the cards sit) have no recommendation and are the owner's; a new block of the list, to be seen on a phone |
| #126 `▦` with one tile | question 2 (the first arrangement on a phone) is open; it opens and sizes several windows in one tap, which needs a device to check |
| #127 tint and glow | paint; question 2 (the glow with one tile) is open |
| #128 the tab's box and the waiting glow | paint, with nothing open: it can follow as soon as it can be looked at |
| #130 the empty tile | a new tile with its own rows and storage; both questions are the owner's |
| #137 a chip drags into the view | a gesture; a drag cannot be tried without a device |

## 3. Protocol and API changes

None to the protocol: the client reads more of version 1.

- `GET /v1/hosts`: `brief`.
- `GET /v1/panes`: `done_at`.
- `GET /v1/colours`: the map, `ETag`, `If-None-Match`; `403 read_only`
  for a reader, `404` from a hub without it.
- `GET /v1/events`: the `colours` event.
- `POST /v1/panes/{address}/input`: `"brief": true` with a text.
- `POST /v1/panes/{address}/resize`: `"held": true` in the answer.

## 4. Security analysis

- **Colours.** The map holds the owner's own directories. It is asked
  for only where the token may write, kept in memory, never logged and
  never written to the device; a reader's client sends no request for
  it. A path is hashed and drawn as text, never interpreted; a name
  that is not one of the thirteen words is dropped, a key that is not
  an absolute path of at most 1024 bytes without a control character
  is dropped, and at most 200 entries are kept.
- **Brief.** A boolean beside a text the watch could already send,
  under the same gate: the owner's *watch may answer*, a writable pane,
  the rate limit. It is sent only to a host that lists it, so no hub is
  handed a field it refuses. Nothing is added to the text.
- **Done, held.** Read-only fields. `done_at` is a number, clamped at
  zero; `held` a boolean.
- **Desk.** Nothing new is sent or stored. A kept desk is validated
  when it is applied.
- No new dependency. Nothing new is logged.

## 5. Privacy check

Fixtures use `alice-laptop`, `/home/alice/...` and `/home/bob/notes`,
the guideline's own worked examples. No real host, person or path.

## 6. Test plan

| # | Test | Kind | Expected |
|---|------|------|----------|
| 1 | `s44_theColourMapIsAWritersAndAReaderIsRefused` | e2e-security | a reader's `GET /v1/colours` is `403 read_only`; no token and a wrong one are `401`; a writer reads `{}` at `rev` 0 and its tag answers unchanged; pins written by another client are read back, `none` among them; a name outside the table, a relative path and a climbing one are refused by the hub and a reader's write is `403`; a reader is listed no `cwd` |
| 2 | `s45_briefGoesWithATextOnlyToAHostThatListsItAndAddsNothingToWhatIsTyped` | e2e-security | the host lists `brief`; a text with the flag is typed as it stands; the flag as a word, or with a key or the mouse, is `400`; a reader's text with it is `403`; nothing more reaches the pane; the token is in no log (`z99`) |
| 3 | `f44_aPinChangesThePanesColourAndTheEventSaysSo` | e2e | a pane's `cwd` gives the formula's colour; a pin moves it; `none` takes it away; a `colours` event follows the write, its text the map's `rev` and nothing else; a write at a stale `rev` is `409` |
| 4 | `f45_aResizeTheHostCannotGiveSaysHeld` | e2e | a window of four panes asked to be 40 columns answers `held`; a size the host gives does not |
| 5 | `f46_aTurnThatEndedIsListedDoneUntilTheHarnessWorksAgain` | e2e | after a `done` notice is cleared by a key the listing keeps `done_at` and the lens says *done* for a harness, quiet for a shell, with nothing in the inbox; a `working` notice takes it away; skipped on a core that never sends it |
| 6 | `ColoursTest` | unit | the guideline's seven worked examples; the trailing slash; a pin, `none`, a pin with a name outside the table; the map's parsing and its caps |
| 7 | `WatchGateTest`: brief | unit | a watch text to a Claude Code pane on a host with `brief` carries the flag with the setting on, not with it off, not to another program, not to a host without the flag; the Enter after it and a key carry none |
| 8 | `JsonTest`: text, hosts, panes, resized | unit | `brief` present with the flag and absent without; `hosts[].brief`; `done_at`; `held` |
| 9 | `LensTest`: done | unit | done under waiting and working, over quiet; a parked pane stays later; a plain shell with `done_at` is quiet; the board counts it quiet |
| 10 | `DeskTest`: hold | unit | inside the half minute the wait is what is left of it; at and after it, none; a clock that went back does not hold for ever |
| 11 | `HeldTest`: the host's word | unit | the word alone marks the tile; without it the comparison decides, as before |
| 12 | `TileFitTest`: zoom out | unit | the window's parked panes are left out, the pane zoomed from kept; alone when every other is parked |
| 13 | `FlowTest.aDirectoryMarksItsPaneOnTheListAndOnItsTab` | UI | `01-list-marks.png`, `02-tab-mark.png`; **not run: no device** |

## 7. Documentation

- `docs/features/panes.md`: the directory's mark on a row; done.
- `docs/features/pane-view.md`: the mark on a tab, a chip and a header;
  held on the host's word; a view in use; zoom out.
- `docs/features/lenses.md`: done.
- `docs/features/watch.md`: brief answers.
- `docs/ARCHITECTURE.md`: the rows for hosts and panes, size, input,
  the desk, and a row for colours.
- The core's `docs/ui-guideline.md` is not this repository's: its
  Android cells for what is left out stay *not yet*.

## 8. Implementation steps

1. This plan.
2. Colours: the formula, the map, the marks.
3. Brief answers from the watch.
4. Done.
5. Held is the host's word.
6. The desk's half minute; zoom out.
7. The UI test, compiled; the run recorded below.

---

## Review (after implementation)

- [x] Diff matches the plan, deviations explained here
- [x] Security rules (AGENTS.md section 2) hold
- [x] Privacy check passed: `scripts/prepush-check.sh` clean and diff read
- [x] Docs and diagrams updated

Deviations:

- The code is one commit after the plan's, not one per step: the five
  changes share `AppModel`, `ViewScreen`, `Json` and the end-to-end
  file, and the lens's new state has to land in the protocol module and
  the app at once for either to build.
- Test 3 was written to hold that a reader hears no `colours` event, as
  the protocol's page says (*every principal that may read the map sees
  it*). The hub sends it to every principal, its text the revision
  alone. The test now holds what is this client's to hold: the event
  carries digits only, and a reader is still refused the map. The
  difference between the page and the hub is the core's to settle.
- The UI test checks the mark on a row and on a tab. The header's rule
  is drawn, not a node, and a pane that is *done* cannot be made from
  the device's side of the test environment.

## Test run

Local, 2026-12-05, `MUXWAY_UI=0 scripts/e2e.sh` against core `7983a1b`,
commit `7023c9f`, run `20261205-231303-7023c9f`: 398 tests, 2 failed, 0
skipped; the secret search clean (238 secrets in 214 logs, none found).

- The two failures are `s04e` and `f25`, which fail on `main` against
  the core since its change of 2026-12-04 (a fit never moves panes) and
  are fixed by pull request 139, not here.
- Because Gradle stops at the protocol module's first failing test, the
  `app` and `wear` unit tests did not run inside that run; its rows for
  them are from `./gradlew :app:testDebugUnitTest
  :wear:testDebugUnitTest` on the same sources just before, which
  passed.
- The five new end-to-end tests (s44, s45, f44, f45, f46) pass.
- Not run: the UI tests, `FlowTest`, the new one among them. No device.
  They compile (`:app:compileDebugAndroidTestKotlin`).

After pull request 139 was merged and `main` merged in here
(2026-12-06, commit `f82ed01`, run `20261206-171332-f82ed01`, core
`7983a1b`): 399 tests, 0 failed, 0 skipped, `s04e` and `f25` among
them, the `app` and `wear` unit tests inside the run; the secret search
clean (239 secrets in 214 logs, none found). The UI tests still not
run.

After the ear (pull request 138) was merged and `main` merged in again
(2026-12-06, commit `34ca388`, run `20261206-172352-34ca388`, core
`7983a1b`): 410 tests, 0 failed, 0 skipped; the secret search clean.
The ear says nothing for a pane that is *done*: it reads the board's
waiting rows, and the board counts done as quiet.

The run on `main` after the merge is recorded as a `test-run` issue by
the workflow.
