# Feature: the second parity round

> One round over the parity issues the December round left (#125, #126,
> #127, #128, #130, #137, and what remained of #129, #134 and #135), as
> one pull request, at the owner's word that the round be run. The plan
> is committed with the code it describes; the owner reviews it with the
> pull request. Every choice an issue left open, and every place this
> round reads the guideline differently from an issue, is in section 2.

## 1. Goal

The web client draws the directory's colour, the waiting pane and the
steps among tiles, lays out the strip from one tile, opens status cards,
asks where a new pane starts, drags a parked chip into the view and fits
some of a window's panes as one. The phone does none of these. The core
`docs/ui-guideline.md` (§1.2 to §1.6) is the contract; the web client
(`web/src/term/projects.ts`, `cards.ts`, `where.ts`, `picks.ts`,
`starters.ts`, `tiles.ts`) is the reference.

| Issue | What is done |
|---|---|
| #134 | the list grouped by project inside each host; the pick of a directory's colour from a hold on a heading (`PUT /v1/colours`) |
| #128 | waiting is a glow, never a filled or bold tab; a tab in the view is a box in its directory's colour; not in the view, stepped back |
| #127 | a tile's header tinted with its directory's colour, a glow of it inside the screen |
| #129 | the status cell first in a header; the waiting tile glows whole; the others step back |
| #125 | status cards under the list |
| #126 | `▦` with one tile lays out the strip |
| #130 | the empty tile: where a new pane starts and what it begins with |
| #137 | a chip of the minimised row drags into the view; the drop wakes it |
| #135 | some of a window's panes fit the window as one; the floor under the scaling |

Out of scope: #133's listening half (section 2).

## 2. Design

The readings of the listing go into the protocol module, where the JVM
suite holds them: `Projects.kt`, `Cards.kt`, `Where.kt` (with
`Starters`), `TileLook.kt`, and in `Tiles.kt` the objects
`SomeOfAWindow` and `StripOut`; `Colours.picked`, `Api.putColours`,
`Api.split` with `dir`, `home` and `start`, and `Host.cwd`, `home`,
`start`, `starters`. The screens only draw them.

### Projects and the pick (#134)

`Projects.of(panes)` gathers one host's panes by exact normalised `cwd`,
in listing order, the panes with none last; `Projects.short` shortens a
heading (`~` for a home of the usual shape, the last three segments).
Inside a host panel: a heading `▌ ~/src/muxway` in the colour, then the
rows (the talk frames inside the project), then `+ pane` for each window
whose first project this is. A project of one pane is its row, the
heading inline. `─ no directory ─` heads the last group only when some
project has a directory, so a reader's list has no headings.

A hold on a heading (the inline one too) opens the pick: the twelve
names, *as the path says*, *no colour*. `AppModel.pickColour` writes
`Colours.picked(map, path, pick)` at the revision last read; `409 stale`
reads the map again and writes once more; any other refusal is said on
the status line.

```mermaid
sequenceDiagram
    participant P as Phone
    participant H as Hub
    P->>H: PUT /v1/colours {colours + pick, rev: 7}
    H-->>P: 409 stale
    P->>H: GET /v1/colours
    H-->>P: 200 {colours, rev: 8}
    P->>H: PUT /v1/colours {colours + pick, rev: 8}
    H-->>P: 200 {colours, rev: 9}
    H-->>P: event: colours (to every client)
```

### The tab, the header, the tile (#128, #127, #129)

`TileLook.of(statuses, focused)` gives each tile its opacities and
tints: the header's tint 34 %, the screen's glow 30 %; a working pane
12 % and 14 %; a waiting tile's glow the ink's at 38 %; while any tile
of several waits, the focused tile untouched, a done tile's screen 0.8,
every other screen 0.5 and header 0.7, and every tile that does not
wait at the working tints.

A tab: in the view a box (border, and its ground at 34 %) in the
directory's colour or the ink; not in the view, no box and 0.6; waiting
the ink's glow, the name in the new palette token `bright` (`#fff3c4`,
`#e9ffe0`, `#000000`), the glyph a filled chip (`StatusCell`); no bold;
the focused tab an accent bar under it. A header: `StatusCell` first
(chip, ring, check or its place kept), then the mark and the name, the
word at the end; the tint on the ground with a line under it; the
accent bar along the top of the focused tile among several; the waiting
tile among several the only one framed in the ink with its glow (on
paper a line twice as thick). The screen's glow is `Modifier.innerGlow`,
about a twentieth of the tile's shorter side deep (#127, question 1),
six dp at least.

### Status cards (#125)

`Cards.of(panes, status)` as the web; `Cards.opening` caps at four;
`Cards.even` is the owner's even split (column tall, row wide, grid
for four). A row under the list, scrolling sideways. A tap opens the
card through `AppModel.Opening`, which carries the arrangement; a hold
adds after the desk's panes, the way *Shift* adds on the web. The panes
left out are named on the status line. A parked pane opened is woken by
the view, as every opening of one is.

### `▦` with one tile (#126)

`StripOut.panes(order, shown, 4)`: the swipe's order (the strip without
the parked panes), from the pane shown, round past the end. The
arrangement the view last had for that count (`Remembered.lastFor`),
else `Cards.even`; for four that is the grid (question 2, taken from
the guideline's rule). Held, `▦` is still nothing with one tile
(question 3). Sizing follows from opening the tiles (question 4).

### The empty tile (#130)

```mermaid
stateDiagram-v2
    [*] --> Asking: + pane, a host with something to ask
    [*] --> Made: + pane, nothing to ask (split at once)
    Asking --> Starting: a row tapped
    Starting --> Made: the hub made the pane
    Starting --> Starting: rate limited, once, after 2 s
    Starting --> Asking: refused, said under the rows
    Asking --> [*]: ×, back, leaving, the source pane gone
    Made --> [*]
```

`Where.rows` and `Where.asks` as the web; `Starters` the fixed six
words. `AppModel.newPane` puts `NewPane(source, into)` up; `into` null
opens `Screen.NewPane`, the tile alone (from the list). In the view the
tile is a leaf of the drawn tree: wrapped beside the tiles (below them
on a tall screen), or over the focused tile with four open. The picks
are `SettingsStore.picks("hub~host")`, written after the host made the
pane, read back through `Where.validDir`, forgotten with the hub and one
by one on a `bad_input`. The chosen card is `SettingsStore.starter()`.

Questions: the empty tile is a **tile** in the view, as recommended for
a phone where two fit, and the whole screen from the list; the picks
are kept in the **app's own storage**. The phone **offers the CLIs**,
as the core's guideline now draws them for a narrow tile (a row of
squares over the rows): the comment asking whether it should is
unanswered, so this is a choice to be turned down. No hardware keys are
bound to the tile (the guideline's Android column binds only the row).

### A chip into the view (#137)

The chip of a pane the token can wake is a drag source on a long press;
its `Dragged` says `chip`. The drop targets are the header's. A drop
sends `later(false)` first and places the pane only on the hub's yes; a
refusal is said on the status line and the chip stays. Let go in place
or where nothing takes it: the pane menu with **☾ wake** first
(question 1); the refusal as the web (question 2).

### Some of a window, the floor (#135)

`TileFit.someFits` names the windows with two or more tiles that are not
all of their panes, every pane listed and writable, the window's layout
naming no pane the listing lacks. For each, `SomeOfAWindow.exact` (a
port of the web's `someExact`) lays out the kept tiles exact, the
hidden panes first in the other windows' tiles' places, the rest in a
20-column stack, and the view sends one window fit with that layout
(and `move` where the host lists it). Its tiles are not held.

The floor: `TileScale.of` never draws below half the *text* setting;
past it the tile is `clipped`, drawn at the floor and panned, and the
header's size says `wider than the tile`.

### Deviations

| Where | What | Why |
|---|---|---|
| #127 | the glow is drawn with one tile too | question 2 is open; the guideline says the web does, and the guideline is the contract |
| #127 | header tint 34 %, not the issue's 18 % | the guideline moved to 34 % with #128 |
| #135 | the tiles follow the host's layout back only when they are every pane of one window | following back a window fitted for some panes needs the hidden panes taken out of the host's tree; left for a device to try |
| #130 | the CLIs are offered | see above |

### Left out: #133, the listening half

The ear's speaking half is in `main` (pull request 138). The listening
half (a button opens the microphone for one utterance, the clip to the
hub's transcriber, a spoken choice answered, anything else typed into
the concierge pane) waits for the core's concierge pane and listen
trigger (muxway#439), which is not built, and the issue asks the owner
to revise the proposal before any plan is written. A slice that answers
only the choices just spoken could be built without #439, but it opens
the microphone from a background service, which Android allows only
under conditions that need a device to try, so it is not done here.

## 3. Protocol and API changes

None to the protocol: the client reads and sends more of version 1.

- `GET /v1/hosts`: `cwd`, `home`, `start`, `starters` (only the six words).
- `POST /v1/windows/{host}/{session}/{window}/panes`: `dir`, `home`, `start`.
- `PUT /v1/colours`: the map at its `rev`; `409 stale`.
- `POST /v1/panes/{address}/resize`: a window layout for some of a
  window's panes (the same request, another layout).

## 4. Security analysis

- **Colours.** Read and written only where the token may write; the map
  in memory only, never logged or stored; the client sends only keys the
  hub would keep and the thirteen words (`Api.putColours` refuses
  others before anything is sent); a path is drawn as text.
- **The empty tile.** A directory the listing named to this writer or a
  pick of this phone, both through `Where.validDir` (the hub's own
  shape), or the word `home`, never both (`Api.split` refuses that);
  a starter only as one of the six words, never a command; no free
  text. A read-only pane has no `+ pane`. The picks stay on the device,
  are forgotten with the hub, and are read back through the same check.
- **A chip's drop** sends one wake for one pane, only for a pane the
  token can wake; a drop nothing takes sends nothing.
- **Some of a window.** Sent only where every pane of the window is
  writable; the hub checks write on every pane of the layout.
- **Cards** read the listing; they send nothing beyond the wake every
  opening of a parked pane sends.
- No new dependency. Nothing new is logged.

## 5. Privacy check

Fixtures use `alice-laptop`, `/home/alice/...`, `/home/bob/...`,
`/srv/www` and `h`, the guideline's own examples. No real host, person
or path.

## 6. Test plan

| # | Test | Kind | Expected |
|---|------|------|----------|
| 1 | `s46_aNewPaneStartsOnlyWhereTheHostSaysAndAReaderMakesNone` | e2e-security | a directory outside the roots, a file, a starter the host has not got, a command as a starter, `dir` with `home`: `400`; the client refuses `dir` with `home`, a relative or climbing path and a command before sending; a reader `403`, no token `401`; nothing made |
| 2 | `f47_aNewPaneStartsInTheDirectoryPickedFromTheRowsOrAtHome` | e2e | the rows: here, the host's directories and picks, home last; a pick starts the pane in it; home makes a pane |
| 3 | `f48_aColourPickIsWrittenAtItsRevisionAndAStaleOneIsReadAgain` | e2e | a pick lands at its revision; a stale one is `409 stale`, read again and written; *as the path says* gives the formula back; a reader is `read_only`; bad keys and names never leave |
| 4 | `f49_twoOfAWindowsThreePanesFitItAsOneWithTheThirdInAStack` | e2e | the two tiles' panes at their asked widths, the third 20 columns, not held; a reader's window fit `403` |
| 5 | `f50_theStatusCardsReadTheListingWaitingAndSleeping` | e2e | a notified pane in waiting, a parked one in sleeping; a reader cannot wake |
| 6 | `RoundTwoTest` | unit | projects and headings; the pick; the cards, their order, the opening and the even split; where rows, the cap, the picks' shape, the starters, the split body and the hosts' fields; `SomeOfAWindow` with a stack and with another window's place; `StripOut`; `TileLook`'s steps and depth |
| 7 | `TileFitTest`: some fits | unit | two of three writable panes fit as one; a read-only pane, or one the token cannot see, keeps the old rule |
| 8 | `TileScaleTest`: the floor | unit | never below half the text setting, clipped past it |
| 9 | `FlowTest.aProjectsColourIsPickedAndANewPaneAsksWhereItStartsAndTheStripLaysOut` | UI | **not run: no device**; compiled |

## 7. Documentation

- `docs/features/panes.md`: projects, the pick, the cards, `+ pane`.
- `docs/features/pane-view.md`: the tab's box and the waiting glow, the
  status cell, tint, glow and steps, `▦` with one tile, the chip's drag,
  the empty tile, some of a window, the floor.
- `docs/ARCHITECTURE.md`: split, colours, size.
- `docs/testing.md`: the unit suite.
- The core's `docs/ui-guideline.md` is not this repository's: its
  Android cells (status cards, the chip's drag, the empty tile's *Web
  only for now*) are the core's to fill in.

## 8. Implementation steps

1. The protocol module's readings and their tests.
2. The tab, the header and the tile (#128, #127, #129).
3. Projects and the pick (#134); the empty tile (#130).
4. Cards (#125); `▦` with one tile (#126).
5. The chip's drag (#137).
6. Some of a window and the floor (#135).
7. End-to-end and UI tests; docs; this plan; the run.

---

## Review (after implementation)

- [x] Diff matches the plan, deviations explained here
- [x] Security rules (AGENTS.md section 2) hold
- [x] Privacy check passed: `scripts/prepush-check.sh` clean and diff read
- [x] Docs and diagrams updated

## Test run

Local, 2026-12-08, `MUXWAY_UI=0 scripts/e2e.sh` against core `40782fc`,
commit `e590c6c`, run `20261208-225048-e590c6c`: **435 tests, 0 failed,
0 skipped**, the five new end-to-end tests among them; the secret search
clean (258 secrets in 229 logs, none found).

- Not run: the UI tests, `FlowTest`, the new one among them. This
  machine has no device (`adb` lists none); they compile
  (`:app:compileDebugAndroidTestKotlin`). Nothing of this round's paint
  or gestures has been seen on a screen.
