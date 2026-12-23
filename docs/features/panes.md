# The pane list

Every pane every hub lists for its token, from each hub's `GET /v1/panes`,
grouped by hub (with more than one) and by host.

```
┌─ muxway · panes ─────── [⚑ 2] [refresh] [settings] ─┐
══ home ══════════════════════════════════════════════
── alice-laptop ───────────────────────── + session ──
┌────────────────────────────────────────────────────┐
│▌ ~/…/muxway * Claude · review ✉ 2  work/0.0         │
│▌ ~/…/muxway * Codex · fix          work/0.1         │
└────────────────────────────────────────────────────┘
▌ ~/…/app    * build   node   work/0.2  ! permission
│  + pane
│              tail                  work/1.0
── bob-desktop ──────────────────────────── offline ──
══ work ═══════════════════════════ ! No connection ══
┌ ! waiting · 1 ┐ ┌ ⟳ working · 1 ┐ ┌ ☾ sleeping · 2 · … ┐  →
  tap to open · hold to pick several
```

- The **desk row**, `▤ desk · 2 panes · row · by web`, sits at the top
  of each hub's panes: the view the owner's clients share, kept by the
  hub (see [desk](desk.md)). A tap opens it; while it holds nothing the
  row is dim and says `desk · empty`; a hub older than desks has no row.

- With several hubs each has a line, `══ name ══`, over its hosts, and
  its own trouble at the line's end; one hub has no line, and its trouble
  shows above the list as before. Hosts of one hub never mix with
  another's. A pane is known by its key, `<hub id>:<address>` (see
  [connect](connect.md)), so a pick of several can span hubs.

- A row begins with the **directory's mark**, `▌` in the colour of the
  directory the pane runs in, for a pane the listing gives a directory
  (`cwd`, a writer's); a pane without one has a faint `│` in its place
  and keeps its ink. The colour is worked out from the path
  alone (`protocol/.../Colours.kt`: one trailing `/` removed, FNV-1a
  32 bit over the path's bytes, `hash mod 12` into the twelve names of
  the core's `docs/ui-guideline.md` §1.5, with the paper theme's own
  hues), so every client paints a pane the same colour with nothing
  stored. A colour the owner **pinned** on a directory from another
  client wins (`GET /v1/colours`, read with the listing where the token
  may write, kept in memory, read again on a `colours` event), and a pin
  of `none` leaves the mark dim and the directory in the row's ink, so
  the pick can be opened again; a hub that answers `404` has no pins.
- **The list is not grouped by directory: every row says its own**
  (the core's `docs/ui-guideline.md` §1.3, decided by the owner on
  2026-12-22; it was grouped from the second parity round until then).
  Inside a host the rows stand window by window in the order the listing
  gives, a window once with all its panes whatever directories they
  stand in, and there is no directory heading and no `─ no directory ─`
  group. After its mark a row carries the **directory**
  (`protocol/.../Projects.kt`), in the directory's colour, shortened:
  `~` for the home directory a path of the usual shape carries, and on a
  phone's width the last segment (`~/…/muxway`); a screen 600 dp wide or
  wider keeps the last three (`~/src/muxway`). The directories of a host
  stand in **one column**, as wide as its longest and no wider than 14
  characters (36 on the wide screen), a longer one cut with `…`, so the
  names line up; a pane with no directory leaves the cell empty, and
  where no pane of a host has one (a reader's list) the column is not
  there. Two rows of one directory say the same path in the same colour,
  which is what ties them together. The whole path is in the [name
  sheet](pane-names.md) and in the pick. The strip is never grouped
  either. The phone's list draws no session line and no window row (the
  tmux tree is the web's) and has no filter; a row's place says its
  session and window.
- A **hold on a row's mark and directory** opens the **pick** of
  that directory's colour, where the hub keeps pins and the token may
  write: the twelve names in their hue, *as the path says* (the pin
  taken away) and *no colour* (`none`), the current one marked. The pin
  is the directory's and not the row's: every row of that directory
  takes it. The pick
  writes the map (`PUT /v1/colours`) at the revision last read; `409
  stale` reads it again, applies the pick to what came back and writes
  once more. A refusal is said on the list's status line. A hub that
  answers `404` offers no pick, and there the hold picks the row as it
  does anywhere else on it.
- After the directory a row is `*` for a pane this token may write, the lens's glyph, the
  pane's name (its alias when its owner named it, see [pane
  names](pane-names.md); else its command and what the program says of itself, or an
  AI agent's name with its mark and its status, see [lenses](lenses.md)), its place
  `host/session/window.pane` dimmed, and the lens's word. A host with
  panes says `online` on its line; a hub whose listing failed shows the
  reason on its line and nothing under it until the next refresh answers.
- `⚑ n` in the header, while any pane waits, counts them across every hub
  and opens the [inbox](inbox.md): the waiting panes oldest first, with a
  question's choices.
- Panes that wrote or mailed to each other in the last ten minutes, the
  partners of partners too (the listing's `talk`, see the core's
  [talk](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/talk.md)),
  form a **group**: within a window their rows are kept together and
  framed as one in the talk hue, like a browser's tab group; a group
  that spans two hosts is framed under each. No message is a
  notification. A pane whose process holds unread
  [mail](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/mail.md)
  carries `✉ n` after its name, in the hue (the row's ink when the row is
  selected); a tap on the envelope opens the pane's [mail
  sheet](mail.md), the rest of the row opens the pane. `✉` beside `⚑ n`
  in the header opens the [messages sheet](mail.md#the-messages-sheet),
  what panes said to panes on every hub, with the count of entries not
  looked at yet.
- A pane with a pending notification shows `! <kind>` in the attention
  colour: `question`, `permission`, `idle` or `done`, see the core's
  [notifications](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/notifications.md).
  A pane running an AI agent the lens names shows `⟳ working` while it
  is busy (see [lenses](lenses.md)), and `✓ done`, the check in an
  outlined chip in the full ink, when its turn ended and it was not set
  to work again (the listing's `done_at`). A pane its owner parked shows
  `☾ later`, dim, in its place, with what waits underneath dimmed after
  the word (`☾ later · ! permission`), as the header and the inbox show
  it; a tap opens it and wakes it (see
  [notifications](notifications.md#later)). A pane its owner named
  shows the alias in bold wherever it is the name: here, in the strip,
  the headers and the inbox.
- Hosts from `GET /v1/hosts` that are online with nothing exposed, and
  hosts that are offline, are listed after the panes.
- **tap** opens one pane. **hold** selects a pane; with a selection, taps
  add or remove panes. A bar appears right under the list, **clear** at
  its left and **open N side by side** at its right, which opens them
  together, up to four.
- Under the panes of a window where one of them is writable, a dim
  `│  + pane` row, drawn once, under the window's last pane. On a host that has something to ask (its entry in
  `GET /v1/hosts` lists `home` or `start`, or `cwd` with more than one
  directory to offer) a tap opens the **empty tile** alone, which asks
  where the pane starts and what it begins with (see [the pane
  view](pane-view.md#the-empty-tile)); back returns to the list and
  nothing was made. On a host with nothing to ask it asks the hub at once
  for one more pane in that window
  (`POST /v1/windows/{host}/{session}/{window}/panes`, beside the pane
  when it is wide, below it when tall) and opens the new pane.
- The **status cards**, one row under the list that scrolls sideways
  (the list keeps its height): a card per status that has panes, in the
  order they are read, **waiting** (the inbox's order, waiting longest
  first), **working**, **sleeping** (the parked panes, parked longest
  first) and **quiet** (a pane with a harness that neither runs nor
  asks, a turn that ended among them); a plain shell is in no card, and
  with no card there is no row (`protocol/.../Cards.kt`). A card's
  heading is the glyph, the word and the count, `· opens the first 4`
  when it holds more; each row is the directory's mark, the write mark,
  the badge (a sleeping pane's with what waits underneath, dimmed), the
  name and the host. A **tap on a card** opens its first four panes as
  tiles in an even split and replaces the view: a column on a tall
  screen and a row on a wide one for two or three, a 2×2 grid for four;
  the panes left out are named on the status line. A **hold on a card**
  adds its panes after the ones the desk holds, up to four. A tap on a
  row opens that pane alone. The sleeping card wakes what it opens,
  where the token may, as every opening of a parked pane does. Nothing
  is asked of the hub: the cards are a reading of the listing.
- `+ session` on the host's edge, for a host whose agent starts sessions
  (`"sessions": true` in `GET /v1/hosts`): a small dialog asks for a name
  (`[a-z0-9_-]{1,32}`); **start** or Enter asks the hub
  (`POST /v1/hosts/{host}/sessions`) and opens the session's first pane,
  **cancel** or back drops it. A refusal (`exists`, `read only`) shows in
  the dialog; a refused split in the list's error line. See the core's
  [new panes and sessions](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/new-panes.md).

## Refreshing

The list is read when the screen opens, every 15 seconds while it is
shown, and on **refresh**. While the screen is shown the app also holds a
long poll on `GET /v1/events?wait=30`; any event re-reads the list at
once, so a new notification appears within a second.

```mermaid
stateDiagram-v2
    [*] --> Listing
    Listing --> Shown: hosts and panes
    Shown --> Listing: refresh, 15 s, or an event
    Shown --> Connect: 401
    Shown --> Shown: error line, list kept
```

## Security considerations

- The colour map holds the owner's own directories: it is read and
  written only where the token may write (a reader gets `403
  read_only` and is told no `cwd`), kept in memory, never logged and
  never stored; a path is drawn as text. The client writes only keys
  that are absolute paths the hub would keep and only the thirteen
  words.
- The status cards read the listing the list shows; they send nothing
  but the wake a parked pane's opening always sends, which needs the
  write grant.

- The list is what the hub says this token may see; the app adds nothing
  and hides nothing.
- Names, commands, titles and notification texts from the hub are shown as
  text with control characters removed. They are never interpreted.
- Addresses from the list are percent-encoded when they go back into a
  request path.
- A new pane or session is a shell started on the host. The app sends a
  direction or a name it checked against the protocol's pattern, and for
  a pane where it starts: a directory the listing named to this writer
  or one it picked before, checked against the shape the hub asks of a
  `dir`, or the word `home`, never both, and a starter only as one of
  the protocol's six words; never free text; the hub's write grant and the agent's flag decide, and the hub's
  answer, not the tap, is what the app acts on. The rows show where the
  listing says a pane is writable or the host starts sessions; a token
  without the grant gets `read only` back.
