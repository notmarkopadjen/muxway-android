# The pane view

One or more panes on one screen, tabs above to switch, one input bar for the
focused pane.

```
[‹] [ ⟳ build ][ ! review ][ logs ] [+]   ▦ ⊡ abc ⚑ 1 ✉ ⚙
┌──────────────────────────────────────────────────┐
│ build · claude · write        ⟳ working 96×28 _ × │
│ $ make test                                       │
│ ok                                                │
│ $ █                                               │
└──────────────────────────────────────────────────┘
 _ [ ? deploy ][ hub.log ]
[Esc] [Tab][S-Tab][^C][↑][↓][←][→][BS] …   [Enter]
> ______________________________ [⌨] [⇪] [◉] [type] [⏎]
 12:00:01
```

## Layout

- `‹` at the top left goes back to the pane list.
- The **tab strip** lists every pane the token may read, in listing order,
  by name: the pane's alias when its owner named it (see [pane
  names](pane-names.md)), else an AI agent's status behind its mark
  (Claude's codename behind the spark), else the command and what the
  program says of itself (see [lenses](lenses.md)). Each tab says three things, each its
  own way (the core's `docs/ui-guideline.md` §1.2). **In the view**: a
  box, its border and its ground (at 34 %) in the directory's colour,
  the ink where there is none. **Not in the view**: no box, stepped back
  to six tenths. **Waiting**, in the view or not: a glow of the ink
  around it, the name in the theme's brightest ink and the glyph a
  filled chip (`!` `?` `z` `✓`), never a filled tab and never dimmed.
  Otherwise the turning ring (`⟳`) while it works and the check in an
  outlined chip (`✓`, still) when its turn ended. No tab is bold; the
  focused one has a bar in the accent under it. Before the name stands the **directory's
  mark**, `▌` in the directory's colour (see [the list](panes.md)): the
  strip is never grouped, so the colour is what ties a tab back to its
  project; a chip of the minimised row carries it too, and a tile's
  header has it as a rule two pixels wide at its left edge. A pane
  without a directory has none. Tapping another tab switches to that pane.
  The strip scrolls when the tabs do not fit and keeps the focused one in
  view, with several panes open as well. The tabs of a group (panes that
  talked lately, see [the list](panes.md)) sit side by side inside one
  frame in the talk hue, pulled next to the group's first tab; `✉ n`
  after a tab's name while the pane's process has unread mail, in the
  hue on a plain tab and in the tab's ink on a painted one, and a tap on
  the envelope alone opens the pane's [mail sheet](mail.md). The panes
  parked for later (`☾`, see [notifications](notifications.md#later))
  are not in the strip: they are the minimised row's (below), and a tap
  there wakes one and brings it back.
- **`+`** after the last tab opens the **add menu**, built from the
  listing the app holds, in this order: `+ pane` (one more pane beside
  the focused one on its host, where the token may type there), `+
  session` (on the focused pane's host, where its agent starts sessions),
  a rule, the panes minimised below (parked for later; a pick wakes
  one), a rule, every other readable pane
  not on screen, grouped by hub (with several), host and session in
  listing order, each as its glyph and name with its place dimmed after
  it, a minimised one too; the place is cut with an ellipsis before the
  name is, and the menu never scrolls sideways. The focused pane and the open tiles are not listed. An entry the
  token or the host does not allow is dimmed with the reason (`read only`,
  `no sessions here`). A pick becomes one more tile, focused; with four
  tiles open the menu's heading says `four open: a pick replaces <focused>`
  and the pick swaps into the focused tile, as a tab does. `+ pane` and
  `+ session` ask the hub (the session through the same dialog as the
  list's); a pick asks nothing. Back closes the menu. The rows are
  `AddMenu.rows` in the protocol module, unit-tested.
- A tap on the **focused pane's tab**, or on the **name in its header**,
  opens the **name sheet**: the program and its status, the address with
  the size and the mode, the folder's whole path, and for a writer on a
  host that names panes a field for the name; see [pane
  names](pane-names.md). A tap on another tile's name focuses it, and the
  header's double tap still zooms.
- **`_`** on a tile's header **minimises** it: the pane is parked for
  [later](notifications.md#later) on its host, the mark every client
  sees, the tile leaves the arrangement and its tab leaves the strip for
  the **minimised row** right above the key row. The row is the panes
  the listing says are parked, less the tiles, oldest parking first,
  each as a tab with `☾`, the glyph of what waits underneath dimmed
  (`☾ · !`) and its name, painted from the listing, nothing of its own
  read. A pane parked from anywhere else (the browser, the list, the
  inbox, the watch, a script) joins the row the same way, and a tile
  whose pane another client parked leaves for the row within a listing.
  A tap on the row's tab wakes the pane and brings the tile back,
  focused; the add menu lists it too, and a pick does the same. A parked
  pane opened from the list, the inbox or a link is woken as it opens.
  The last tile minimises too: the next awake pane of the strip takes
  the tile, or, with none awake, the app goes back to the list, the desk
  saying so (`view: "list"`). Because the row is the host's mark, every
  client shows the same one with nothing in the desk (see [the
  desk](desk.md)); the pane's size is released when it is minimised, as a
  closed tile's is. Minimising is a write: `_` is dim on a read-only
  pane and on a host whose agent is older than the mark, and a parked
  pane a reader opens stays a tile, its name leaning under `☾ later`.
  A chip of a pane the token can wake also **drags into the view**: a
  long press lifts it, and it drops as a header does (the middle of a
  tile takes that tile's place, an edge brings it in beside, the bar
  between two tiles lays it across; with four tiles every tile is a
  middle). The drop sends the wake (`POST /v1/panes/{address}/later`)
  and places the pane once the hub took it; a wake refused is said on
  the status line and the chip stays in the row. A chip let go in place,
  or where nothing takes it, stays parked, nothing sent, and opens the
  pane menu with **☾ wake** first. A tap is still the wake and the tile.
- The **controls** sit at the right end of the same row: `▦` with
  several panes the next arrangement, held, equal shares; with **one
  tile** `▦` lays out the strip: the panes of the strip open as tiles
  along it from the pane shown, coming round past the end as the swipe
  does, four at most, the pane shown focused, in the arrangement the
  view last had for that many tiles, else an even one (a column on a
  tall screen and a row on a wide one for two or three, a grid for
  four). The parked panes are the minimised row's and stay there,
  unwoken; nothing is written, so a reader has it too; it is off only
  when the strip holds no other pane; `⊡` zoom
  (with several panes, or a pane whose window has more); `abc` the
  on-screen keyboard (only with the hardware keyboard setting); `⚑ n`
  while any pane waits (the
  [inbox](inbox.md)); `✉`, with the count of messages not looked at,
  while panes talked (the [messages sheet](mail.md#the-messages-sheet));
  `⚙` settings.
- A **swipe** left or right across the page moves the focus to the next
  or previous tile, or with one tile open swaps the strip's next or
  previous pane into it, coming round at either end as `]` and `[` do
  in the browser; the panes parked for later are not on the way, being
  the minimised row's and not the strip's. With the *hardware keyboard*
  setting on, `Ctrl+]` and `Ctrl+[` on a hardware keyboard do the same
  from anywhere in the view, the line and direct typing included (see
  *Typing*). A tab **held and let go in place** (the drag's long
  press without a move), or dragged and let go where nothing takes it
  (the strip, its own tile, the keys), opens the **pane menu**: *open
  beside* opens its pane beside the focused one, as the browser's
  Shift+click does; *⇆ beside <partner>*, one row per pane this one
  talked with lately (four at most, see [the list](panes.md)), lays
  that pane beside it as the browser's `L` does: swapped next to it when
  it is open, opened after it when there is room, in the place of the
  tile focused longest ago when four are open (`protocol/Beside.kt`,
  unit-tested; from a tab whose pane is not open, the pane first takes
  the focused tile, as a tap on the tab would); *✉ mail* opens the pane's
  [mail sheet](mail.md) with its line focused; *⇗ share* opens the
  [share sheet](share.md) for a writable pane, on a hub that shares
  panes. A tile's header held and let
  go in place opens the same menu without *open beside* and, with
  several tiles, with *⬌ across the width* and *⬍ across the height*,
  which lay the tile across the whole view, over or under the rest, or
  left or right of it, by the side its middle is on (the browser's `e`
  and `E`; dim with *already* when it is). A tab held and **moved**
  drags as a header does, and dropped on a tile or on the bar between two it lays
  its pane out there (see the tree of splits below): with one tile open,
  a drop on the right part of the screen makes two columns, on the
  lower part two rows.
- One pane fills the screen. Several panes start **side by side in
  landscape** and **stacked in portrait**, each with an equal share; `▦`
  cycles the arrangements that make sense for the count: two panes have
  a row and a column; three add a main pane on the left with the others
  stacked beside it, and a main pane on top with the others in a row
  below; four add a two-by-two grid. The bar between two panes drags to
  resize them; no pane goes under fifteen percent; `▦` held gives every
  split equal shares again. The arrangement is a **tree of splits**, the
  browser's (`protocol/Tiles.kt`): long-press a pane's header and drop
  it on another tile's middle to swap the two, on its upper, lower, left
  or right part to split that tile's place that way with the dragged
  pane on that side, its old place closing up and every share equal
  again; drop it on the bar between two tiles to lay the pane across
  that split, over or under a row, left or right of a stack, by the half
  of the bar it lands on; `▦` goes back to the presets. The bar between
  two tiles of a group, side by side, carries the chain in the talk hue
  (two links, drawn), as the browser's divider does. A tab from the
  strip drops the same way: the tab of an open tile as its header
  would; the tab of a pane not open takes the tile's place from its
  middle, as a tap on it takes the focused tile's, comes in as one more
  tile from an edge, the others keeping their places, or comes in
  across the split from a bar; with four panes open, tiles and
  minimised together, the whole tile is its middle and the pane takes
  its place, and a bar says `up to 4 panes side by side`. A header or a
  tab dragged and let go where nothing takes it, its own tile, the
  strip or the keys, changed nothing and opens the pane menu where it
  started, as the hold without a move does. A tile closed or
  minimised leaves a made tree closed up around it. **Zoom**: `⊡`, or
  a double tap on a header, shows the focused pane alone and remembers
  the tiles it came from; `⊡` from that pane goes back to them, in
  their places and arrangement; from a pane opened alone, it opens the
  window's panes side by side in the window's order (four at most).
  The panes parked for later stay in the minimised row either way, the
  pane zoomed from excepted: a pane parked while the view was zoomed in
  does not come back with the others, a parked neighbour gets no tile
  and none is woken; with every other pane of the window parked the
  pane stays alone and `⊡` is not offered (`TileFit.zoomOut`).
  The arrangement is the phone's own and never reaches the host, except
  when the tiles are every pane of one window: then they **follow the
  host** (the listing's `window_layout` becomes the tree and its shares,
  taken whenever the host's shape differs from the tiles', not over a
  change made here in the last three seconds nor the layout this view
  sent) and what is changed here moves the panes on the host (see
  *Size*; the arrangement goes as the window's layout
  without a size). Moving them needs every pane of the window writable:
  otherwise `▦`, the bars and the drops are off and the tiles only
  follow, a drop saying so. Each header is painted like its
  tab, with the pane's name (the alias when it has one; the folder it
  works in and its status after it in italics, dimmer; see [pane
  names](pane-names.md)), its mail
  count `✉ n` when it has one (a tap on it opens the [mail
  sheet](mail.md)), `read-only` when the token cannot write
  (nothing for write), the
  lens's word (`! permission`, `⟳ working`; `☾ later` with what waits
  underneath dimmed after it, for a parked pane, whose name in the
  header is in italics), for a question or a permission the notice's
  own words after the word (`? question · deploy to staging?`, one
  line, cut, in the room the name leaves), the size, and `⇗ n`, dim, while
  the pane has live [shares](share.md) made by this token (a tap opens
  the share sheet);
  the header **begins with the status cell**: the filled chip of a
  waiting pane, the ring of a working one, the check of a turn that
  ended, else its place kept so the names line up, the word staying at
  the end without a second glyph; a header too narrow gives up the
  notice's text first, then the word, then the folder and the status,
  and never the status cell or the name. A tile of a pane with a
  directory carries its colour as a **tint on the header's ground** (34
  %, with a line of it under the header) and as a **glow inside the
  screen's edges** (30 % at the edge, fading to nothing about a
  twentieth of the tile's shorter side in, the middle the theme's
  ground), with one tile too, as the web draws it; a working pane steps
  back to 12 % on the header and 14 % in the screen. A **waiting** tile
  among several is the only frame that glows: its shadow in the ink
  around its box, its screen's border in the ink and the glow inside its
  edges the ink's (38 %) in place of the directory's (on paper, which
  has no glow, a line of the ink twice as thick). The focused tile has
  the accent's bar along its header's top and the bold name, and a
  border in the dim ink like the others. While any tile waits the others
  **step back**: the focused tile not at all, a done tile's screen to
  eight tenths, every other tile's screen to a half and its header to
  seven tenths, and every tile that does not wait takes the working
  tints (`protocol/.../TileLook.kt`); opacity only, so nothing moves,
  nothing is dimmed when nothing waits nor with one tile. A tile of a
  group has its edge in the talk hue, thin and dimmed. A question asked with fixed answers
  (`muxway ask` on the host) shows its choices as buttons after the word:
  a tap sends the choice to the asking process through `/answer`,
  nothing is typed into the pane, and the attention goes with it; the
  buttons are dim on a read-only pane and while an answer is on its way
  (see [notifications](notifications.md#questions-with-fixed-answers)).
- A tile shows **its own pane or nothing**. An address is a position
  (`work/1.1`), and the host renumbers panes when one of their window
  closes, so a tile learns which pane it is for by the pane's id
  (`pane_id` of the listing) when it opens, or from its first read when
  the listing had no entry yet, and takes no read that names another
  pane at its address; a tile reopened at an address another pane has
  moved to starts empty, never with the old pane's kept screen. While a
  tile has nothing of its own to draw yet it **warms up** like the tube:
  a bright line across the middle of the box holds until the first
  frame, then opens into the box with a bloom and settles through
  scanlines, in the theme's ink, 600 ms, the frame coming up under it;
  with *effects* off the box is blank until the frame. Never a borrowed
  screen, never a spinner. When the host renumbers a tile's pane, the
  tile **follows it** to its new address (the addresses change, the
  focus and the arrangement stay);
  when the pane is gone, the tile closes with a word in the status
  area, `<name> is gone` (on the list, when it was the last), and no
  other tile changes pane. `Follow` in the protocol module decides,
  from each listing, which tiles move and which are gone; unit-tested.
- The view is the **desk** (see [desk](desk.md)): half a second after a
  change of the tiles, the focus, the arrangement or a split's shares
  it is written to the focused tile's hub, and another
  client's change to the desk is followed within a second, the focus
  excepted. **A view in use is not moved**: a key or a text sent, the
  line typed into, a tile tapped or the arrangement changed marks the
  view used, and another client's desk is not applied within half a
  minute of the last of them (`Desks.holdMs`); the newest one is
  applied when the view is quiet again, unless this phone wrote the
  desk in between. Scrolling a pane's history is not use.
- The line under the input shows the time of the last successful read, or
  the error.

## The empty tile

`+ pane` in the add menu does not make a shell at once where the host
has something to ask (its `GET /v1/hosts` entry lists `home` or `start`,
or `cwd` with more than one directory to offer): an **empty tile** takes
the new pane's place, one more tile beside the others (below them on a
tall screen), or, with four open, in the focused tile's place, and
**nothing is made on the host**. The tile is this phone's alone: in no
desk, seen by no other client. It takes the focus, and the line is
nobody's while it has it; a tap on another tile moves the focus and
leaves it standing.

```
┌ new pane · alice-laptop ─────────────── × ┐
│ start                                       │
│ [$ shell] [✳ Claude] [⬡ Codex] [Gemini] …   │
│ 1  ▌ here · ~/src/muxway                    │
│ 2  ▌ ~/src/app                              │
│ 3  ▌ ~/notes                                │
│                                             │
│ 0    ~  home                                │
└─────────────────────────────────────────────┘
```

- **What the pane begins with**, where the host names its starters
  (`"start": true`, `"starters"`): a square for the shell and one for
  each AI CLI of the protocol's fixed list (Claude, Codex, Antigravity,
  Gemini, Copilot, OpenCode), one the host has not got set back and
  dead. A tap **chooses** a square and makes nothing; the choice is
  remembered on the phone for the next empty tile on any host (the
  shell where the host has not got it).
- **Where it starts** (`protocol/.../Where.kt`): *here* first, where
  the pane being split stands (*where it stands* when the phone was not
  told its directory); the host's other directories from the listing,
  newest activity first, parked panes among them; the directories this
  phone started a pane in lately on that host; each once, fourteen rows
  at most, the first nine numbered; and last, apart, `~  home`, never a
  path. A directory is offered only where the host lists `cwd`, home
  only where it lists `home`.
- A **tap on a row** sends the split (`"dir"` for a directory, `"home":
  true` for home, neither for *here*, `"start"` with the chosen word)
  and the tile becomes the new pane; while the host answers it says
  `starting…` and takes no other tap. A `rate limited` answer is tried
  once more after its two seconds. A refusal is one line under the rows
  and the tile stays. `×`, back, or leaving the view takes the tile
  away, and nothing was made; so does the pane it would split going
  away.
- The last picks are kept on the phone per hub and host, the last
  fourteen, written only after the host made the pane, read back
  through the shape the hub asks of a `dir`, forgotten when the hub is
  removed and one by one when the host refuses one.
- The pane list's `+ pane` row opens the empty tile alone; back returns
  to the list.

## The body

The hub sends the pane's last `lines` rows with tmux's colour sequences
(`ansi=1`). The client keeps only SGR sequences and the links a program
names (OSC 8), drops every other escape
and control character, and renders rows of styled spans:

```mermaid
flowchart LR
    H[hub: content with SGR] --> K[Ansi.keep: text, newline, tab, SGR and OSC 8 links only]
    K --> R[Ansi.rows: spans with colour and attributes, cut at pane width]
    R --> A[AnnotatedString per theme: 16-colour table, 256 cube, true colour]
    A --> T[Text in the bundled monospace font, scaled to fit]
```

- **Size.** A pane you may write to **always follows its tile**: there
  is nothing to turn on. The pane on the host is sized to the columns
  and rows that fit the tile at the **text** setting, the way a terminal
  tells tmux its size: `POST .../resize`, debounced, once per distinct
  size. **A window keeps the size it was given**: leaving the view hands
  nothing back, so a session carries the size it is being shown at and
  coming back finds it as it was. `fit: auto` gives a window back to
  tmux, and the app sends it only for the pane of a tile closed or
  minimised while the view stays open, never on the way out. A pane you
  may not write is drawn scaled instead, since nothing may size it. The
  header shows the size. The
  person at the host sees the change, as with any terminal that attaches.
  While the on-screen keyboard is
  up the tile is half its height, so the host keeps its size until the
  keyboard goes. If another terminal sizes the window meanwhile, the
  phone sends its size once more after twenty seconds and then leaves it,
  because two clients fitting one tmux window can only fight: the header
  shows the host's size in the alert colour with "held". **Held is the
  host's word**: a resize the host could not give answers
  `"held": true`, and the tile says so on that alone; where the answer
  carries no such word (the size was given, or the agent is older) the
  size that came back is compared with the one asked, as before
  (`TileFit.heldSize`). A held tile is
  drawn scaled to the tile: the text shrinks until the
  host's columns fit and no row is cut twice; what the phone asks of
  the host stays the cells that fit at the **text** setting, so a tile
  scaled to the host's columns never asks for them (`TileScale`). The
  usual cause is the host's floor: a fit never takes a neighbour under
  20 columns or 5 rows, so a pane whose window holds three panes side
  by side is never under 62 columns (three floors and two dividers),
  whatever the phone fits; a lower **text** setting or a thinner window
  on the host is the way round it. When the size the host kept is
  **another client's** fit, the header says so instead, `held by web ·
  Chrome`: the listing's `sized_by` names the token and the label that
  client gave itself (this phone sends its device model as its label,
  `Label` in the protocol module), and **the client touched last
  wins**: typing into the pane here, a key sent to it, its tile tapped
  into focus or the keyboard going away with it focused sends this
  phone's size once more, two seconds apart at most, so the pane you are
  using takes its size back, while a browser tab left open at the desk,
  which nobody touches, keeps still and says who has it. The host helps:
  it keeps what each client last asked a window to be and puts it back
  when a command from that client lands there, so typing is enough and
  nothing need be sent. `held` alone
  means nobody is named: the floor, a terminal at the host, or this very
  phone's own size the host could not keep.
  A pane shorter than the tile sits at the bottom with empty rows
  above; nothing can make 27 host rows fill 44. **One fit per window:**
  tiles that are every pane of one tmux window, every one writable, fit
  the window as one (`"scope": "window"` with a `layout`), laid out as
  the tiles are, so each pane is its tile and the host's panes follow
  the phone's arrangement and its dragged splits
  (`docs/plans/2026-10-29-one-window-fit-and-parity.md`). The layout is
  exact: each pane gets as many cells as its tile holds, a split side by
  side is as wide as its tiles plus a divider between each two and as
  tall as the shortest, a stack as tall as its tiles plus the dividers
  and as wide as the narrowest, so no pane is given rows its tile cannot
  show; the tiles of a stack lose a header each and a tile across from
  them keeps that much spare. The first tile's pane carries the fit;
  the others send nothing; a header says "held" when the host did not
  keep the share the layout gave its pane. A layout whose shape is not
  the window's moves panes on the host, which renames them: the tiles
  follow their panes by id and keep their arrangement. On a host that
  lists `move` a fit never moves panes unless it says so, and this fit
  means to, so it carries `"move": true` there and no such field
  elsewhere (an older hub refuses a body with it); a host that answers
  `"layout_dropped": true` took the size alone, and the listing is read
  again for the window as it is
  ([muxway-android#132](https://github.com/notmarkopadjen/muxway-android/issues/132)). Tiles that are
  only **some** of a window's panes (two or more), when every pane of
  the window is listed and writable, **fit the window as one too**: the
  open panes laid out as the tiles are, exact, and the panes not open
  first in the places of the other windows' tiles at those tiles' cells,
  the rest in a stack at the right, 20 columns wide
  (`protocol/.../Tiles.kt`, `SomeOfAWindow`), so the host shows a
  window shaped for the tiles and no tile is held; every such window of
  the view is fitted so, not only one. The tiles follow the host's
  layout back only when they are every pane of one window. Where a pane
  of the window is read-only, or the window's layout names a pane the
  token cannot see, the old rule stays: they share one
  fit, because two fits on one row can only undo each other: the focused
  tile's pane fits (or the first of them, when the focus is in another
  window) and the others say "held", are scaled to their
  tile and keep the size they have; the focus moving to another tile of
  the window moves the fit there, and the pane left behind keeps its
  size until the view is left.
  A tile that is **the only open one of its window** — alone in the
  view, or beside tiles of other windows — sizes its whole window
  instead (`"scope": "window"`), with the pane zoomed over its siblings
  (`"zoom": true`, tmux's own zoom) when the window holds any, so no
  neighbour is squeezed to make room for the phone's screen. The
  siblings are counted from the window's layout in the listing
  (`window_layout`), so a pane the token cannot see counts too: a window
  resized without the zoom is unzoomed by the host and the pane keeps
  its share, half the width beside one neighbour, and reads *held*. A pane that
  **gives way to another** in the view keeps the size it was given and is
  not sized again when it comes back at that size; the panes the view
  sized keep their size when the view is left.
- **Floor.** A scaled tile is never drawn below **half the *text*
  setting**: a pane too wide for its tile at that size is drawn at it,
  what does not fit is clipped and the drag pans it sideways, and the
  header's size says `wider than the tile`.
- **Width.** In a pane nothing may size, rows are shown at the pane's own width, as tmux
  shows them, and the font is sized so that width fits the tile, never
  larger than the **text** setting. A 96-column pane on a phone comes out
  small but intact, a 194-column one half that size; full-screen programs
  keep their layout. tmux sizes a window to its smallest attached
  terminal and fills the rest with dots, which is what a phone sees
  without fit.
- **Zoom.** Pinch zooms between half and four times the fitted size; when
  the text is wider than the tile it scrolls sideways.
- **Reflow.** The **reflow** setting applies when fit is off, and to a
  held tile: rows reflow to the columns that fit at the current size
  instead of the pane being scaled; pinch then changes the margins. For shells and logs; a
  full-screen program's layout breaks under it, so it is off by default.
- **Colour.** The 16 base colours come from the theme (darker variants on
  paper), 16–255 are xterm's cube and grey ramp, true colour is passed
  through. Bold, dim, italic, underline and inverse are drawn.
- **Font.** DejaVu Sans Mono is bundled (`THIRD_PARTY.md`) so box drawing,
  block and symbol glyphs line up. Glyphs it lacks fall back to the system
  fonts; wide characters and emoji may push a row out of line.
- **Tap.** A tap on the content is a left click at that cell on the
  host, for a program that asked its terminal for the mouse (Claude
  Code's menus, for one), which the listing's `mouse` flag says; on any
  other pane a tap only focuses the tile and nothing is sent. The hub
  needs the mouse addition to the protocol
  (`docs/plans/2026-10-24-mouse-input.md`); a hub without the flag never
  gets a click. The cell is found from the screen as the host
  describes it: the content's last rows are the screen, less the blank
  rows at its bottom the hub counts in `trimmed`, so a tap lands on the
  row it shows whatever the screen holds. A tap on the row the program
  waits on, the cursor's row from the listing (or the last row shown,
  when the cursor is on a blank one below), also gives the text line
  the focus: tapping Claude Code's `❯` box or a shell's prompt means
  *type here*.
- **Changes.** A writable pane on a host whose owner named preview
  roots is asked for git's view of its repository every ten seconds
  (`GET …/git`): the header shows `⎇` with the counts at its right,
  `⎇ +3 ~5 −1`, `⎇ ✓` when nothing has changed, and nothing when the
  pane's directory is in no repository the host shows (asked again
  every minute). A tap on the count opens the **changes sheet**, the
  browser's window: its bar names the repository, its branch and how
  far it is ahead of or behind its upstream, then the counts; the body
  is the changed paths as a tree, directories first, folded or unfolded
  by a tap, with a mark and a colour per file: `+` added or untracked
  (the ok colour), `~` modified, `−` deleted (dim, struck), `→` renamed
  (the old path after it), `!` conflict (the alert colour, bold); `●`
  after the mark says the change is staged. The sheet asks again every
  five seconds. A tap on a file opens the file sheet with a `diff` /
  `file` switch: the diff (`GET …/git/diff?path=`) as rows, `+` in the
  ok colour, `−` dim and struck, hunk and file headers dim; `file` as
  the preview shows it. A deleted file has its diff only, an untracked
  one the file only; a binary file's diff says so. Code, in a file or a
  Markdown fence, comes with its colours (see [look](look.md)). See the
  core's `docs/features/changes.md` for what the host runs and why it
  is safe.
- **Copy a block.** A long press on a row copies the block it is in,
  the browser's rule: the rows down one bar (`│`, `┃`, `|`, `>`), a `●`
  or `❯` row with the rows indented under it, a `⎿` result with its
  rows; without the bar, the marker and the indent, and the status line
  says how many rows. Nothing goes to the host.
- **Links.** A web address in a row, `http` or `https` and nothing else,
  is underlined dotted, in the colour the pane gave it (drawn under the
  row from its layout), and opens with a tap through the system's handler, in
  the browser; the punctuation after it stays text, a bracket it opened
  stays in, and an address wrapped onto a second row opens up to the
  row's end. A tap on a link is not a tap on the pane: nothing goes to
  the host, mouse mode or not. A program may name the address itself
  (OSC 8, as Claude Code does for a file or a work item): the label is
  the link, underlined the same way, a tap opens the address and a
  long press shows it in the status line, since the label may say
  anything; only `http` and `https`, 2048 characters at most, without a
  control or space character, are taken, and the label of any other
  address is text (`Ansi.target`). A path of the host's inbox
  (`…/20261025-102235-56fwge.png`, any extension of one to eight
  lowercase letters or digits) is a link too, underlined the same
  way, in any pane, and on
  a host whose owner named preview roots (`preview` in the hosts
  listing) any path with a slash in it or from `~` ending in a type the
  host shows (the protocol's list: sources, scripts, markup, data,
  config and templates, `Makefile`, `Dockerfile`, `LICENSE` and such
  without an extension, images, PDF, anything else under a root as a
  download, never a secret), in a writable pane: a tap opens the file in a sheet over
  the pane, an image as itself, a text as it is, a Markdown file
  rendered as the terminal would draw it (headings, lists, quotes, code,
  tables, rules; *plain* shows the source; a path in it is a link too,
  opened from the same pane), a PDF framed page by page (the platform's
  renderer, the first twenty pages), anything else as its
  download only, with the name, the size, `⤓` (saved under Downloads
  under the file's own name), *open* for the types the phone shows
  (handed to the system read-only from the app's cache) and `×`. When
  the host found a relative path elsewhere in the pane's repository
  (above the pane's directory, or in another worktree: the hub's
  `Muxway-File` header), a dim row under the bar names the file,
  `found /home/alice/src/feature/docs/a.md`, so the reader sees which
  tree answered; the pane's own file has no such row. What
  the host will not serve says `the host does not preview this file`.
- **Names.** In a writable shell pane (by its program: `bash`, `zsh`,
  `fish`, `sh` and their kind) on a host whose agent lists directories
  (`dir` in the hosts listing), every name of an entry of the pane's
  current directory that appears on the screen, after `ls`, `tree`,
  `git status` or in prose, set off by the row's edge, blank space, a
  bar, a quote or a bracket, is a link: a tap on a directory types
  `cd -- 'name'` and Enter, a tap on a file opens it the way the
  *a file opens with* setting says, and a long press on either puts the
  quoted name on the input line with a space after it, nothing sent
  (the web's Shift+click). Only a name the host listed links,
  nothing is underlined (a listing is all names), and a web address, an
  inbox file or a path with a slash comes first where they overlap. See
  [shell helper](shell-helper.md); off with the *names* setting.
- **Scrolling.** The body is a list of rows, newest at the bottom; a
  one-finger drag or a wheel scrolls back through the `lines` the hub
  sent (the pane's scrollback), and new output keeps the bottom in view
  until you scroll up. A program that has the mouse (the listing's
  `mouse` flag) gets a vertical drag as its **wheel** instead, a notch
  per row of movement, whatever the rows; a full-screen program on the
  alternate screen without it (Claude Code before its mouse mode, a
  pager) has no scrollback to fetch, so when the rows fit the tile a
  drag sends a `PageUp` or `PageDown` per third of the tile's height;
  one request at a time.
  Claude Code scrolls its transcript on both. The notches of a drag go
  counted (`docs/plans/2026-10-26-wheel-count.md`): the rows since the
  last request gather behind the one in flight and go as the next
  request with their `count`, at the cell the finger was last at, 50 a
  request at most and a few requests pending, the other direction
  starting a fresh one, so a long drag is a few requests and the
  program keeps up with the hand. A hub from before the count refuses
  it once; the notches then go one by one for the rest of the session.
  The list underneath takes no drags then, and never
  the system's stretch effect, so the drag reaches the pager and a
  sideways swipe reaches the page.

## Reading

Every open pane is read on its own loop while the screen is resumed:
`GET /v1/panes/{address}?lines=N&ansi=1` with `If-None-Match`, the
focused tile every `every` seconds (Settings, 2 by default), the other
tiles and the minimised panes every twice that: the phone's own
cadence, slower than the browser's one and two seconds, since a phone
polls on a battery and a radio; *every* set to 1 matches the browser.
An unchanged pane answers `304` and costs a few
bytes. Leaving the screen or the app stops the loops. The event long poll
and a re-list every 15 s run on every screen once connected, so tabs and
the list stay current.

## Typing

The bar at the bottom types into the focused pane, when the listing says
it is writable:

- the key row sends one named key at once: `Esc` pinned at the left,
  `Enter` pinned at the right, and between them, scrolling: `Tab`,
  `S-Tab`, `^C`, arrows, `BS`, `^D`, `^Z`, `^L`, `PgUp`, `PgDn`, `Home`,
  `End`; the keys are tinted by group, discreetly on the border and the
  ground, never the ink: editing, direction, control, function (the
  web's tint tokens, mirrored in `ui/Theme.kt`);
- with **assume a hardware keyboard** on, the text line takes focus
  without raising the on-screen keyboard, so a physical keyboard or a
  dictation keyboard types straight in; `abc` in the top row raises it when
  wanted. The input connection stays up either way, which is what a
  dictation app needs;
- hardware keys reaching the screen (keyboard, D-pad, a glasses touchpad
  mapped to D-pad) send the matching named key: arrows, page up and down,
  home, end, tab, escape, enter, backspace. While the text field has focus
  it keeps its own keys, and two are the line's: `Enter` sends,
  `Shift+Enter` starts a new line.
- the **text line** wraps and grows upward to six rows, then scrolls
  inside. A text with several lines reaches the pane as one paste,
  between the bracketed-paste marks when the program asked for them, so
  Claude Code takes it as one message and bash as one block it shows
  before `Enter` runs it. The rows the line takes beyond one are not a
  resize: the pane keeps its size while a message is
  written, and the rows scroll under the line instead.
- right of the line, in this order: `⌨` the keyboard, `⇪` files
  (where the host has an inbox), `◉` the microphone (where the hub has
  a transcriber), **type**, and `⏎`;
- **direct typing**: with the *hardware keyboard* setting on and the
  text line not focused, every key of a hardware keyboard goes to the
  focused writable pane as pressed, the browser's direct typing: a
  printable character as text, Ctrl or Alt with a character of the
  grammar as `C-x` or `M-x`, the named keys (arrows, `Tab`, `Shift+Tab`
  as `BTab`, `Enter`, `Esc`, `Backspace`, `Insert`, `Delete`, `Home`,
  `End`, the pages, `F1` to `F12`) by name with their modifiers; the
  status line says `direct`. A tap on the line takes the keys back, and
  back from the line gives them to the pane again; nothing goes from a
  read-only pane. Without the setting the named keys still go by name;
  letters wait for the line. Two chords are the view's and never reach
  the pane: `Ctrl+]` moves to the next tile and `Ctrl+[` to the
  previous, coming round at the ends, or with one tile open swaps the
  strip's next or previous awake pane into it, as the swipe does;
  direct typing stays on, so the next pane is typed into at once, and
  from the line the line keeps the focus and follows the pane
  (`Chords.pane` in the protocol module decides; whoever needs the keys
  themselves, a terminal's `Escape` or telnet's escape, sends them from
  the keyboard window);
- **type** sends the text as typed, without `Enter`;
- **`⏎`** (send), the keyboard's send action, or a hardware `Enter` sends the
  text and then `Enter`;
- what was sent shows **one round trip later**: text, keys and `Enter`
  go with `?read=1` and the view's own `lines` and colours, so the
  pane's screen comes back on the send's own answer and is drawn at
  once, its `ETag` kept for the next conditional read and the pane's
  identity checked as on a read; with `Enter` after text, `Enter`'s
  frame is the one taken. A hub that answers `204` (older than
  2026-11-09) is read as before, and the regular read goes on either
  way. A mouse input is read as before;
- the **keyboard**: `⌨` opens the web client's board over the bottom of
  the pane view, for the focused pane: F1 to F24 (F13 and up go as
  Shift+F1 to F12), the main block with its shifted legends, latching
  Shift, Ctrl and Alt (a double tap locks one), Caps and Num Lock, the
  navigation keys, the keypad and a column of command keys (*Attn* `^C`,
  *Clr* `^L`, *EOF*, *Susp*, *Kill*, *Word*, *Home*, *End*, *Rev*,
  *Back*). A tap sends at once, as text or as a key of the protocol's
  grammar; Ctrl or Alt with `;` is dimmed, and on a host whose agent does
  not list `keys: 2` so are the keys only the grammar has. The board
  scrolls sideways on a narrow screen; `_` folds it, `×` or back closes
  it. A read-only pane has no keyboard. The board and its rules are
  `Keyboard` in the protocol module, tested on the JVM, and the core
  repository's `docs/features/keyboard.md` describes them;
- the **microphone**: when the hub has a transcriber (asked once, with
  the first listing after connecting) a `◉` button sits between the text
  line and *type*, in every state, so a press and its release are one
  gesture. The first press asks for the microphone permission. **Held**,
  it records until the finger lifts; **tapped**, it records and the next
  tap stops, as the browser's button and `v` do. While
  recording, a level meter in block characters and the seconds take the
  line's place; the button becomes `■`, and it, a tap on the meter, or sixty seconds stops the clip,
  which goes to the hub as a 16 kHz mono WAV, and the words it heard land
  on the line, after a space when something was typed, with the line
  focused: nothing is sent until *send*. *cancel* or back drops the clip.
  A hub without a transcriber shows no button. Refusals show in the
  status line like a refused send, and pass after four seconds as the
  browser's toasts do: `Microphone refused`, `No microphone`,
  `Too short`, `One clip every five seconds`, `Transcriber unavailable`;
- **files**: where the host's agent has an inbox (`GET
  /v1/panes/{address}/files` is `204`, asked when the pane opens and
  kept for a minute) a `⇪` button sits right of `⌨`: it opens the
  system picker, and a file goes to the host's inbox and its path lands
  on the line with a space after it, focused, unsent. An image the
  keyboard inserts or a clip with a file pasted into the line goes the
  same way. While a file goes the line reads `⇪ shot.png · 2.1 KiB…`.
  Refusals land in the status line, one per file, with the file's name:
  `not a type the host takes`, `too large, 8 MiB at most`, the hub's
  code in words. See [attachments.md](attachments.md);
- **suggestion**: while a writable shell pane is typed into, the rest
  of a known line is drawn dim after the text in the field: a line this
  phone sent before, a command the screen shows was typed at a prompt,
  a starter of the command row, or after a command that takes a file a
  name of the pane's directory (a directory with its slash). A tap on
  it, a swipe right across the field, or `→` in the key row while it is
  drawn takes it into the field (`→` is the console key when none is);
  on a hardware keyboard, with the caret at the end of the text, `Right`
  takes it whole and `Ctrl+Right` its first word, into the field. `⏎`
  sends the text as typed, never the ghost. With direct typing the
  ghost is drawn in the pane after the cursor, where the screen's
  cursor row confirms what was typed, and `Right` takes it whole,
  `Ctrl+Right` a word, both sent as text. See
  [shell helper](shell-helper.md); off with the *suggest* setting.
- **completion**: while a word is being typed, a row above the line
  offers, for the first word, what the program takes — Claude Code's,
  Codex's or Antigravity's slash commands, or a shell's starters and the lines sent to a shell
  from this phone — and for any word two letters in the words on the
  pane's screen, newest first, each marked `⇥` after the commands; eight
  at most. A tap takes one onto the line with a space after it, ready
  for the rest; the row goes when the word is finished or nothing
  matches any more. Nothing from another pane and nothing the hub said
  is ever offered (`Complete` in the protocol module, the browser's
  rules);
- the **command row**, between the key row and the text line, is for the
  program in the pane and scrolls sideways. Claude Code's pane (the lens
  decides) gets `/clear`, `/exit`, `/compact`, `/rename`, `/model`,
  `/resume`, `/usage`, `/context`, `/help` and the browser's fifteen
  more of its slash commands behind Claude's mark; a Codex pane its
  eleven (`/new`, `/quit`, `/compact`, `/model`, `/approvals`, …) behind
  the hexagon, an Antigravity pane its twenty-two (`/clear`, `/exit`,
  `/rewind`, `/resume`, `/plan`, …) behind the chevron; a shell gets `exit`,
  `htop`, `claude`, `claude -c`, `claude --resume`, `codex`, `agy`, `gemini`,
  `git status`, `git diff`, `git log`, `git pull`, `git push`, `git
  stash`, `git stash pop`, `make`, `make test`, `npm test`, `npm run
  build`, `docker ps`, `tmux ls`, `ls`, `ls -la`, `pwd`, `cd ..`,
  `clear`, `history`, `df -h`, `free -h` behind `$`, each AI starter with
  the mark of what it starts, then after a bar the last eight lines sent
  to a shell from this phone, newest first.
  Each button is tinted by its tone like the keys by their group: danger
  red (`/clear`, `exit`), start green (`/resume`, `claude`), info blue
  (`/help`, `git status`), the rest amber. A tap sends the command and
  `Enter` as *send* does; `/rename` puts `/rename ` on the text line and
  focuses it. Any other program has no row.

After anything is sent the pane is read again at once. A read-only pane
shows `read-only` instead of the bar, and no gesture or hardware key sends
anything to it.

A Wear OS watch shows a pane's tail with a few of these answers, through
the phone; see [watch.md](watch.md), *The pane screen*.

A pane that **exits on its host** is read no more: a read answers `404
not_found`, or names the pane that took its address, and the next
listing of its hub, asked at once, says it is gone (its host is listed
without it): the tile leaves the view by itself with the word, and with
no tiles left the pane list shows. A tile whose host is away (offline,
or its agent reconnecting) keeps its screen and its error until the host
is back.

## Closing a pane

Every tile's header has `×`. Where the host's agent runs with
`--allow-close` and the pane is writable, tapping it asks on the header,
`close the pane on alice-laptop? y n`, or `end session work on
alice-laptop? y n` when the pane is the only one of its session (the
listing's `last`), since closing it ends the session; `y` closes the
pane on the host, ending what runs in it, and the tile leaves (the list
shows when it was the last); `n` keeps it. Elsewhere `×` closes the tile alone: its fit is
given back and the view goes on without it, or back to the list when it
was the last. See the core's `docs/features/new-panes.md` (Closing a
pane).

## Security considerations

- The empty tile sends a directory the listing named to this writer or
  one this phone picked before, checked against the shape the hub asks
  of a `dir` (absolute, no `.` or `..` segment, no control character,
  1024 bytes at most), the word `home`, never both, and a starter only
  as one of the protocol's six words: never free text, never a command.
  A read-only token has no `+ pane` and no empty tile. The picks hold
  directories of the owner's hosts and stay on the device.
- A chip of the minimised row lifts only where the token may wake it,
  and its drop sends one wake for one pane; a drop nothing takes sends
  nothing.
- A window fitted for some of its panes is fitted only where every pane
  of it is writable: the hub still checks write on every pane of the
  layout (`403 read_only`).

- Text loses control characters before it leaves, the newline excepted:
  it is the one the hub admits, and the agent delivers a text with one
  through a tmux buffer, never a shell, with the paste marks written by
  tmux. The keyboard cannot insert the others, and the app refuses to
  send anything over 4096 bytes. Keys,
  whether tapped, swiped or pressed on hardware, come from the protocol's
  list; nothing else can be sent. A swipe sends one key per answered
  request, so it cannot flood the hub.
- No input bar on a pane the hub marked read-only. If a listing lied, the
  hub refuses the write with `403` and the status row says "Read only".
- A spoken clip goes to the hub only, with the bearer token, and the hub's
  checks stand in front of the transcriber: the write grant, the WAV
  header, the size, one clip per five seconds. The clip lives in memory
  until the hub has answered and is dropped; nothing is stored or logged.
  The microphone is open only between the taps, with the permission the
  system asked for at the first one, and `RECORD_AUDIO` is used for
  nothing else. The transcript is cleaned as typed text is and shown on
  the line before anything is sent, so a hostile transcriber gets words
  on a line you read, nothing more.
- A file goes to the hub only, with the bearer token, and the hub's
  checks stand in front of the host's inbox: the write grant and mark,
  a known type sniffed, 8 MiB, one per two seconds. This client sends a
  file under the cap and, of its own name, at most an extension of one
  to eight lowercase letters or digits, and types nothing: the path
  lands on the line for you to send. See [attachments.md](attachments.md).
- A link a program names (OSC 8) opens only as `http` or `https`,
  bounded and clean, through the system's handler, and never sends
  anything to the host; its label is the program's and may lie, which
  is why a long press shows the address first.
- The command row sends what you could type: a fixed string from the
  app's own list, or a line you sent before, and `Enter`. Nothing from
  a pane, a title or the hub reaches the list; a pane dressed as Claude
  Code or a shell only chooses which row shows. The recent lines live in
  the app's private preferences, with the settings; a line that looks
  like it carries a credential (`token`, `password`, `secret`,
  `Authorization`, an API key, a `mxt_` prefix, or an upper-case
  `NAME=value` assignment) is never kept there.
- Pane content is text, never interpreted beyond colours and attributes:
  only `ESC [ <digits ; :> m` survives, with parameters read as bounded
  integers; titles, hyperlinks, cursor movement, DCS and everything else
  is dropped before the text reaches the screen. Bodies are capped at
  2 MiB and parsing is linear.
- With **block screenshots** on, the system refuses screenshots and
  recents thumbnails of this screen.
- A link's target is pane content, so it is untrusted: only `http://`
  and `https://` runs become links, `javascript:`, `intent:`, `file:`
  and every other scheme stay text, and the address goes to the system's
  view intent as the string that was printed, never to the app itself. A
  tap on a link sends nothing to the host, so a program cannot use one to
  provoke a click at a cell. A pane can print a misleading address, as
  any terminal can; the browser shows where it went.
- A tap sends only a button name and a cell inside the pane; the hub
  checks the grant, the mark and the ranges, and the agent sends nothing
  to a program that has not enabled the mouse.
- A resize is a write: it is only sent for a pane the listing marks
  writable, within the protocol's bounds, once per size with a debounce,
  and the hub enforces the grant, the mark and its one-per-second limit.
