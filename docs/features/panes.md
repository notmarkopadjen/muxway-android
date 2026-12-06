# The pane list

Every pane every hub lists for its token, from each hub's `GET /v1/panes`,
grouped by hub (with more than one) and by host.

```
┌─ muxway · panes ─────── [⚑ 2] [refresh] [settings] ─┐
══ home ══════════════════════════════════════════════
── alice-laptop ───────────────────────── + session ──
* build        node          ! permission
┌────────────────────────────────────────────────────┐
│* work/0.0     Claude · review ✉ 2                   │
│* work/0.1     Codex · fix                           │
└────────────────────────────────────────────────────┘
│  + pane
  work/1.0     tail
── bob-desktop ──────────────────────────── offline ──
══ work ═══════════════════════════ ! No connection ══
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
  (`cwd`, a writer's on a host with preview roots); a pane without one
  has no mark and keeps its ink. The colour is worked out from the path
  alone (`protocol/.../Colours.kt`: one trailing `/` removed, FNV-1a
  32 bit over the path's bytes, `hash mod 12` into the twelve names of
  the core's `docs/ui-guideline.md` §1.5, with the paper theme's own
  hues), so every client paints a pane the same colour with nothing
  stored. A colour the owner **pinned** on a directory from another
  client wins (`GET /v1/colours`, read with the listing where the token
  may write, kept in memory, read again on a `colours` event), and a pin
  of `none` takes the mark away; a hub that answers `404` has no pins.
  The list is not yet grouped by directory and the phone offers no pick:
  [muxway-android#134](https://github.com/notmarkopadjen/muxway-android/issues/134).
- A row is then `*` for a pane this token may write, the lens's glyph, the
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
  `│  + pane` row: a tap asks the hub for one more pane in that window
  (`POST /v1/windows/{host}/{session}/{window}/panes`, beside the pane
  when it is wide, below it when tall) and opens the new pane.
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

- The list is what the hub says this token may see; the app adds nothing
  and hides nothing.
- Names, commands, titles and notification texts from the hub are shown as
  text with control characters removed. They are never interpreted.
- Addresses from the list are percent-encoded when they go back into a
  request path.
- A new pane or session is a shell started on the host. The app sends a
  direction or a name it checked against the protocol's pattern, nothing
  else; the hub's write grant and the agent's flag decide, and the hub's
  answer, not the tap, is what the app acts on. The rows show where the
  listing says a pane is writable or the host starts sessions; a token
  without the grant gets `read only` back.
