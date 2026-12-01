# Feature: fit is not a feature

> Status: approved by the owner on 2026-11-25 in the console, as the
> amendment to the core's plan of the same round, *one size per window*
> ("We should remove the fit feature. I actually never used it without
> having to fit. So it should always fit and remove all references. All
> of this should be implemented in the other clients as well, such as
> mostly Android."). The core's plan
> (`muxway/docs/plans/2026-11-25-one-size-per-window.md`,
> notmarkopadjen/muxway#356) has the host's lease behind this, the web
> client's side and the protocol note; this page is the phone's.

## 1. Goal

Fit is a per-tile switch today: `⤢` in the controls, on by default for
every writable pane, tapped to send the size once more and held to turn
it off for the focused tile. The owner has never used it off. So there
is nothing to turn on: a pane the token may write **always follows the
tile it is drawn in**, and a pane it may not is drawn scaled, since
nothing may size it — not because fit is off.

Three things follow, and they are the plan:

1. The switch and everything kept for it go.
2. A tile that is the **only open one of its window** sizes that
   window, where today only a tile **alone in the view** does. Beside a
   tile of another window it sizes its own pane inside a window shape
   that cannot hold it, so the host grows the window around panes the
   view does not show and the tile reads *held*.
3. A window **keeps the size it was given**. Leaving the view hands
   nothing back, and input carries this device's label so that typing
   takes the size back with nothing sent.

Out of scope: the watch (it draws no tiles and sizes nothing), the
glasses and MIDP clients (their own round), and the host's lease, which
is the core's.

## 2. Design

- **Always fit.** `ViewScreen` drops `fitOff`, `fit` and `fitAgain`;
  the `⤢` button goes from the controls and its line from the help
  sheet. `PaneTile` loses `fitAsked`: a tile is sized when its pane is
  writable and no other tile of its window carries the size
  (`fitting = !shared && pane?.writable == true`), and the header shows
  the size for every writable pane.
- **The only open tile of its window sizes the window.** `PaneTile`
  takes `sole` (no other tile shares its window) in place of the old
  "alone in the view"; `fitWindow = sole`, and `zoom` goes with it when
  the window holds siblings, as before. A zoom moves no pane, so it
  needs the write grant on the shown pane alone; laying a window out
  (`scope: "window"` with a `layout`, when the tiles are every pane of
  one window) needs it on all of them, and that path is unchanged.
- **A window keeps its size.** `AppModel.releaseFits` becomes
  `keepFits`: the view's `onDispose` cancels the pending fits and sends
  nothing. A tile **closed or minimised** while the view stays open
  still hands its pane back (`closeTile` → `release`, `fit: auto`), and
  a tile that gives way to another keeps its size (`keep`), as today.
- **Input carries the label.** `Json.text`, `Json.key` and `Json.mouse`
  take a `client`, `Api.type`, `Api.key` and `Api.mouse` pass it and
  refuse one that is not `Label.of` itself, and `AppModel` sends
  `clientLabel`, the same label a resize carries. The host keeps what
  each client last asked a window to be and puts it back when a command
  from that client lands there, so the pane you type into takes its
  size back and nothing need be sent. A hub older than this ignores the
  field.
- **The arrangement path that only ran with fit off** goes with it: with
  fit on the layout rides on the window fit, so nothing is left to send
  a layout without a size (`AppModel.arrange` keeps no caller).
- **A pane nothing may size** is drawn scaled to its tile (`TileScale`),
  as a held one is; the *reflow* setting's wording follows.

A window's size, after this plan:

```mermaid
stateDiagram-v2
    [*] --> Automatic: tmux sizes the window
    Automatic --> Ours: a writable tile is drawn, alone of its window (zoom) or with its siblings (layout)
    Ours --> Ours: the tile is resized, the keyboard goes, the view is left (kept, nothing sent)
    Ours --> Theirs: another client sizes the window (sized_by says who; the tile reads held and draws scaled)
    Theirs --> Ours: typing, a key, a tap into focus (the touched-last rule, at most one in two seconds)
    Ours --> Automatic: the tile is closed or minimised (fit: auto)
```

The touched-last rule, with input carrying the label:

```mermaid
sequenceDiagram
    participant P as Phone
    participant H as Hub
    participant A as Host agent
    P->>H: POST /v1/panes/{address}/input {"text", "client": "Pixel 9"}
    H->>A: input, with the client
    A-->>A: the window's lease moves to this client, at the size it last asked for
    A-->>H: the pane's next frame
    H-->>P: 200 (content, pane, ETag) — the size is back, nothing resized
```

## 3. Protocol and API changes

Compatible, version 1 throughout:

- `POST /v1/panes/{address}/input` takes `client`, the device's model as
  `Label.kt` keeps it (printable ASCII, 32 characters, *phone* when
  nothing is left), exactly as a resize carries it. A hub from before
  this round ignores the field.
- `POST /v1/panes/{address}/resize` is unchanged. What changes is who
  sends what: `scope: "window"` with `zoom` for a tile that is the only
  open one of its window, and `{"fit": "auto"}` no longer on the way out
  of the view — only for the pane of a tile closed or minimised while
  the view stays open.

```json
POST /v1/panes/alice-laptop/work/0.0/input
{"text": "make test\n", "client": "Pixel 9"}
```

## 4. Security analysis

- **What an attacker gains.** Nothing new. Sizing a window was already a
  write; this plan removes a switch and sends the same request in one
  case more. The label is a name the host shows and leases by, never a
  grant: a client that claims another's label can take a window's size,
  which is a nuisance to a token that already holds the write grant on
  the pane.
- **Grants.** A tile sizes only a pane its token may write; a zoom over
  siblings needs that grant on the shown pane alone, a `layout` on every
  pane it names (the hub refuses otherwise — `s04e`), and a read-only
  pane is drawn scaled and asks for nothing (`s04b`).
- **Input across the boundary.** `client` is validated client-side
  (`require(client == Label.of(client))`) and built by `Label.of`, which
  keeps printable ASCII and 32 characters; it is JSON-encoded like any
  other field, and the hub caps and cleans it again.
- **Logs.** Nothing new is logged. The label is a device model, not a
  secret, and no pane content, token or address is added anywhere.
- **Dependencies.** None added.

## 5. Privacy check

The docs, unit tests and the end-to-end suite use `alice-laptop`,
`work`, `ask` and `Pixel 9`; no real host, person or token appears, and
the screenshots come from the UI run against the test hub.

## 6. Test plan

| # | Test | Kind | Expected |
|---|------|------|----------|
| 1 | a read-only pane asks for no size | e2e-security (`s04b`) | the resize is refused; the tile draws scaled |
| 2 | a `layout` names exactly the window's panes and moving them needs write on all | e2e-security (`s04e`) | unchanged by this plan; still refused without the grants |
| 3 | a desk body with more panes than the hub takes | e2e-security (`s43`) | refused — nine panes now, the core's cap having risen to eight |
| 4 | `Json.text`, `Json.key`, `Json.mouse` with and without a label | unit (`InputTest`) | `client` carried when given, absent otherwise |
| 5 | `Api.type` / `key` / `mouse` with a label that is not `Label.of` itself | unit | refused before the request |
| 6 | a pane sized on the host, and the window handed back | e2e (`f15`) | unchanged: the resize lands, `fit: auto` gives it back |
| 7 | a pane alone sizes its window, tmux zooming it over its siblings | e2e (`f22`) | unchanged by the wider rule: the window takes the size, no sibling squeezed |
| 8 | tiles that are every pane of a window fit it as one, laid out as the tiles | e2e (`f25`) | unchanged: one layout for the window |
| 9 | another client sizes the window, then this one types | UI (`FlowTest`) | *held by* in the header, and the size comes back on the input alone |
| 10 | two grouped tiles side by side | UI (`FlowTest`) | both headers show a size — nothing to turn off; screenshot `both-sized` |
| 11 | the help sheet | UI (`FlowTest`) | no fit row |

The UI run needs a device; this machine has none, so the run is recorded
with `MUXWAY_UI=0` and says so.

## 7. Documentation

`docs/features/pane-view.md` (*Fit* becomes *Size*: always, the only
open tile of a window, a window keeps its size, the touched-last rule
with input, the controls, the strip's line, *Width*),
`docs/features/connect.md` (the *reflow* setting's wording),
`docs/ARCHITECTURE.md` (the *size* row of the endpoint table),
`README.md`. The core's `docs/ui-guideline.md` §1.4 is the shared
statement and is the core's to change.

## 8. Implementation steps

1. Protocol module: `Json.text` / `key` / `mouse` and `Api.type` / `key`
   / `mouse` take the label; `InputTest`.
2. `AppModel`: `keepFits`, and the label on every input.
3. `ViewScreen`: the switch and its state out, `sole` in, the
   arrangement-only path out; `HelpSheet`, `ConnectScreen`.
4. `FlowTest`, docs, the version. Run (`MUXWAY_UI=0`), record, pull
   request.

---

## Review (after implementation)

- [x] Diff matches the plan, deviations explained here
- [x] Security rules (AGENTS.md section 2) hold: a tile sizes only a
      pane its token may write, a zoom needs the grant on the shown pane
      and a layout on every pane it names, and the label is a name the
      host leases by, never a grant
- [x] Privacy check passed: `scripts/prepush-check.sh` clean and diff read
- [x] Docs and diagrams updated

Deviations:

- One unrelated fix rode along: a security test offered a five-pane desk
  as a body the hub refuses, and the core's cap had risen to eight with
  its eight-tile view, so it offers nine.
- `main` took *minimise is later* (#118) while this waited. The merge
  keeps that row — it is the listing's parked panes, not the view's —
  and releases the pane's **size**, not its fit, when a tile is
  minimised; a renumbered pane carries only the tiles seen awake along.
- `AppModel.arrange` keeps no caller, and `Api.arrange`, `Json.arrange`
  and `Tiles.layoutFor` are left to the tests alone. They are the
  protocol's own surface and stay for now; removing them is its own
  change.
- `fit: auto` is still sent for the pane of a tile closed or minimised
  while the view stays open. Only the way out of the view hands nothing
  back, which the docs now say in both places.

## Test run

The full suite without the UI run, **381 tests, 0 failed**, on `4395737`
against a hub built from the core's `main` with #356 in it
([#123](https://github.com/notmarkopadjen/muxway-android/issues/123),
`20261201-184700-4395737`); the secret search found nothing. Before
this page and its test, the same suite passed 380 on `952d04c`
([#122](https://github.com/notmarkopadjen/muxway-android/issues/122)),
and before the merge with `main` on `9d3cda3`
([#120](https://github.com/notmarkopadjen/muxway-android/issues/120)).
This machine has no `adb` and no emulator, so the instrumented steps
wait for a device (`ui-skipped.txt`), as the pull request says.
