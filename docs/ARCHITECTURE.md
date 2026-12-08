# Architecture

The Android client speaks [protocol v1](https://github.com/notmarkopadjen/muxway/blob/main/docs/protocol/v1.md)
of the muxway hub, JSON mode, and nothing else. Kotlin, Jetpack Compose,
minimum Android 8.0 (API 26). A Wear OS app and a watch face ship with it
from the same repository, because the Data Layer between a watch and a
phone connects only apps with the same package name and signing key.

## Modules

```mermaid
flowchart LR
    subgraph protocol[protocol: pure Kotlin]
        P[Api, Json, Models, Lens, Board, Input, Ansi, Setup, HubUrl, MailRows, Feed, Shares]
    end
    subgraph app[app: the phone]
        UI[ui: Connect, Scan, Panes, Share, View] --> M[AppModel]
        M --> F[files: Attachments]
        M --> S[store: SettingsStore, Vault]
        S --> KS[(Android Keystore)]
        W[watch: AttentionService, Notifier, WatchBridge, Speaker]
    end
    subgraph wear[wear: the watch]
        L[BoardListenerService] --> C[complications, tile, list, OpenPaneActivity]
    end
    subgraph watchface[watchface: Watch Face Format]
        F[watchface.xml, fonts]
    end
    M & W --> P
    C --> P
    P -- "HTTPS, Authorization: Bearer" --> H[(hub)]
    W -- "Data Layer /board" --> L
    C -. slots .-> F
```

- **protocol** has no Android dependency. `Api` makes one blocking request
  per call with `HttpURLConnection`; `Json` reads the hub's answers
  defensively; `Input` filters what is typed; `Ansi` keeps colour and
  attribute sequences out of pane content and drops every other escape,
  then turns the text into styled rows; `HubUrl` decides which URLs are
  acceptable; `Lens` (one per AI coding agent, Claude Code's so far) and
  `Board` say what a pane is up to and rank the panes for a glance. The
  end-to-end suite runs this layer on the JVM against a real hub.
- **wear** and **watchface** are described in [features/watch.md](features/watch.md).
- **store** keeps settings in app-private preferences and the token in
  `Vault`: AES-256-GCM with a key generated inside the Keystore.
- **AppModel** is the one view model: which screen is open, the pane list,
  one `PaneState` per open pane, and the calls into `Api` on the IO
  dispatcher.
- **files** reads a content URI the keyboard, the picker or a share
  handed over into memory, under the inbox's cap, with the type checked
  against its list; see [features/attachments.md](features/attachments.md).
- **ui** is four Compose screens and a handful of widgets drawn as a
  terminal: monospace, box-drawing frames, square corners.

## Screens

```mermaid
stateDiagram-v2
    [*] --> Connect: no hub or token stored
    [*] --> Panes: stored
    Connect --> Panes: save and connect
    Panes --> View: tap one pane
    Panes --> View: hold several, open side by side
    Panes --> View: the desk row, or started here after a view
    View --> Panes: panes / back
    Panes --> Connect: settings
    View --> Connect: settings
    View --> Connect: token refused
    Panes --> Connect: token refused
    [*] --> Share: a file shared from another app
    Share --> View: tap a pane that takes files
    Share --> Panes: cancel / back
```

See [features/connect.md](features/connect.md), [features/panes.md](features/panes.md),
[features/pane-view.md](features/pane-view.md) and
[features/attachments.md](features/attachments.md).

## Flows

### Reading and typing

```mermaid
sequenceDiagram
    participant V as View screen
    participant M as AppModel
    participant H as hub
    loop every N seconds while the screen is resumed
        V->>M: pollOnce(address)
        M->>H: GET /v1/panes/{address}?lines=N, If-None-Match
        H-->>M: 200 pane + content, or 304
        M-->>V: PaneState: content, updated, error
    end
    V->>M: type(address, text, enter)
    M->>H: POST .../input {"text": ...}
    M->>H: POST .../input {"key": "Enter"}
    H-->>M: 204
    M->>M: forget the ETag, pollOnce
```

### The pane list and notifications

```mermaid
sequenceDiagram
    participant L as Panes screen
    participant M as AppModel
    participant H as hub
    L->>M: refreshList
    M->>H: GET /v1/hosts, GET /v1/panes
    H-->>M: hosts, panes with mode and attention
    loop while the screen is resumed
        M->>H: GET /v1/events?after=cursor&wait=30
        H-->>M: events (or empty after 30 s), next
        M->>M: any event: refreshList
    end
```

### The watch

```mermaid
sequenceDiagram
    participant H as hub
    participant S as AttentionService (phone)
    participant W as watch
    participant A as MainActivity
    loop while the watch setting is on
        S->>H: GET /v1/events?wait=30, then GET /v1/panes
        S->>S: Board.rank, notifications
        S->>S: Speech.next: the lines for the ear, to the Speaker (with the speak setting)
        S->>W: Data Layer /board
    end
    W->>S: /pane/read, /pane/key, /pane/text, /pane/answer, a clip (WatchRequests → WatchGate)
    S->>H: GET the pane, POST input, POST answer, POST transcribe
    S-->>W: /pane/tail, /pane/done, /clip/heard
    W->>A: muxway://open?pane=address (through the Wear companion)
    A->>A: openLink: grammar, listed? then View
```

See [features/watch.md](features/watch.md), [features/notifications.md](features/notifications.md) and [features/ear.md](features/ear.md).

## Protocol features used

Everything the app asks of a hub, as `protocol/.../Api.kt` sends it. The
core's `docs/protocol/v1.md` is the specification; this table is the
client's side of it.

| Feature | Request | Used by |
|---|---|---|
| hosts and panes | `GET /v1/hosts`, `GET /v1/panes`; a host's `sessions`, `close`, `keys` and `rename` flags decide what the UI offers, its `move` flag whether the tiles' window fit says `move`, and its `brief` flag whether the watch's texts ask for a brief answer; a pane's `done_at` is the lens's *done* (`Lens.kt`); a pane's `alias` is its name first, its `cwd` the folder in the tile header, its `talk` partners draw the groups and its `mail` the `✉ n` count (`protocol/.../Groups.kt`, `Lens.kt`); its `pane_id` (`%<digits>`, else none) is what a tile knows its pane by, so a tile follows the pane when the host renumbers it and closes when the listing lacks it (`protocol/.../Follow.kt`) | pane list, strip, tiles, watch service |
| reading a pane | `GET /v1/panes/{address}?lines=N&ansi=1` with `If-None-Match`; `304` when unchanged; colour kept, every other escape dropped; an answer whose `pane_id` is not the tile's is not drawn, and a `404` or such a stranger has the hub listed again at once (once per two seconds) | pane view, the watch's tail |
| typing | `POST /v1/panes/{address}/input` with `{"text"}` (control characters removed, 4096 bytes at most); from the pane view with `?read=1&lines=N&ansi=1`, the view's own read parameters, so a `200` is the view's next frame at once (content, trimmed, pane, `ETag`) and a `204` is read as before (`AppModel.send`); a text from the watch to a Claude Code pane on a host that lists `brief` carries `"brief": true` (`WatchGate.text`), the phone's own never | input bar, watch |
| keys | the same with `{"key"}`; the grammar (`C-`, `M-`, `S-` on any key, chords) where the host says `keys: 2`, the old names elsewhere | key row, keyboard, hardware keyboard, watch |
| mouse | the same with `{"mouse": {button, x, y}}`, only when the pane reports the mouse on; `count` (2 to 50, wheel buttons only) turns the wheel that many notches in one request, left out where the hub answered `bad_input` to it | taps, the notches of a drag |
| size | `POST /v1/panes/{address}/resize` with `{cols, rows}`, `scope: window` and `zoom` for a tile that is the only open one of its window, `scope: window` and a `layout` naming the window's panes when the tiles are every one of them (`protocol/.../WindowLayout.kt`), or some of them with every pane writable, the rest laid out of the way (`SomeOfAWindow` in `protocol/.../Tiles.kt`), with `"move": true` on a host that lists `move`, where a fit otherwise never moves panes, and the listing read again on `layout_dropped`, `{"fit": "auto"}` gives a window back, sent for the pane of a tile closed or minimised and not when the view is left (a window keeps the size it was given); every resize, and every input, carries `client`, the device's model (`Label.kt`), and the listing's `sized_by` says who holds a window's size, for the header's *held by* and the touched-last rule (`Held`, `Refit` in `ui/TileFit.kt`); `"held": true` in a resize's answer is the host's word that it could not give the size, and without it the size that came back is compared (`TileFit.heldSize`) | tiles |
| split, new session, close | `POST /v1/windows/{host}/{session}/{window}/panes` with `dir` or `home` and `start` where the host's `cwd`, `home`, `start` and `starters` say so (the empty tile, `Where.kt`), `POST /v1/hosts/{host}/sessions`, `POST /v1/panes/{address}/close`, where the host allows them; a pane's `last` makes the close question *end session* | pane view, pane list |
| changes | `GET /v1/panes/{address}/git` every ten seconds for a writable tile on a host with `preview` (every five while its sheet is open; a `404` is asked again after a minute), `GET /v1/panes/{address}/git/diff?path=` for a path the status listed, drawn as text | the count in a tile's header, the changes sheet, the file sheet's diff |
| naming a pane | `POST /v1/panes/{address}/alias` with `{"alias"}` (`[a-z0-9-]{0,32}`, empty clears), for a writable pane on a host with `rename`; the answer's pane replaces the tile's until the listing is asked again | the name sheet |
| later | `POST /v1/panes/{address}/later` with `{"later": true}` or `{"later": false}`, for a writable pane on a host with `later`; a pane's `later` and `later_at` make the lens's fourth state, the inbox's order and the minimised row | the header's `_` (minimise), a tap on the row's tab, the openers, the watch's reply menu |
| names | `GET /v1/panes/{address}/dir` with `If-None-Match`, every two seconds for the focused tile and five for the others while it shows a shell pane that carries `cwd` on a host with `dir`, and at once when `cwd` changes; a `404` is asked again after a minute; the entries make the names on the screen links (`protocol/.../Names.kt`) | the pane's rows, a tap on a name |
| events | `GET /v1/events?after=cursor&wait=30&limit=50`, a long poll; a `question` may carry `choices` | pane list, watch service, the lens |
| answers | `POST /v1/panes/{address}/answer` with `{"choice"}`, one of the choices the listing's `attention` carries; a host says `ask` in `/v1/hosts` when its agent takes them | the tile header, the inbox, a notification's actions, the watch's reply menu |
| inbox | `GET /v1/inbox`, every waiting pane the token may read, oldest first, asked of each hub every five seconds while the sheet is open | the inbox sheet |
| mail | `GET /v1/panes/{address}/mail`, a pane's mailbox, for the pane the sheet shows and each partner the token reads, every five seconds while the mail sheet is open; `POST /v1/panes/{address}/mail` with `{"text"}` alone (1 to 4000 characters, no origin), for a writable pane the token may write; the rows are built by `protocol/.../MailRows.kt` | the mail sheet, its line |
| talk | `GET /v1/talk?limit=100`, every hub's feed, with each listing and every five seconds while a sheet is open; `protocol/.../Feed.kt` merges, names and counts it | the messages sheet, the `✉ n` count in the headers |
| shares | `GET /v1/shares` (a `404` says the hub is older than shares and hides the entry), with the listing until answered and every ten seconds while the sheet is open; `POST /v1/panes/{address}/shares` with `{"ttl", "password"}` (60 to 604800 seconds, 8 to 64 printable characters, checked here first) for a writable pane; `DELETE /v1/shares/{id}`; a pane's `shared` is the header's `⇗ n` (`protocol/.../Shares.kt`) | the share sheet, the pane menu, the tile header |
| transcription | `GET /v1/transcribe` (`204` or `404`) to know there is one, `POST /v1/transcribe` with `audio/wav` | microphone button, the watch's clip |
| files | `GET /v1/panes/{address}/files` (`204` or a refusal) to know the pane takes them, `POST` the same as `multipart/form-data` with one part `file` of any type, 8 MiB at most, named `file.<ext>` for a kind the host does not know (`protocol/.../Files.kt`; a hub before 2026-11-04 answers `415`); the path answered lands on the input line | `⇪`, a paste into the line, a share from another app |
| a file shown | `GET /v1/panes/{address}/files/{name}` for one of the inbox, `GET /v1/panes/{address}/preview?path=` for a path a writable pane printed, on a host with `preview`, 8 MiB at most; the answer's `Muxway-File` header, when the host found a relative path above the pane's directory or in another worktree, is the file's path on the host, shown under the sheet's bar | the file sheet |
| desk | `GET /v1/desk` with `If-None-Match`, with every listing and at once on a `desk` event; `PUT /v1/desk` half a second after a change of the view (the focused tile's hub's panes, the focus, the arrangement with its tree and shares; no `order`, and no `minimised`: the row is the listing's parked panes), unless the hub has it or the view opened from it; a `404` says the hub is older than desks and hides the row, a `read_only` stops the writes; a desk another client wrote is not applied to a view used in the last half minute (`Desks.holdMs`) (`protocol/.../Desk.kt`) | the desk row of the list, the pane view |
| colours | `GET /v1/colours` with `If-None-Match`, with every listing (an event brings one, the `colours` event among them), only on a hub where the token may write a pane; the pins win over the formula of `protocol/.../Colours.kt`; a `404` says the hub has no map; `PUT /v1/colours` writes the owner's pick at the revision read, read again once on `409 stale` | the directory's mark on a row, a tab, a chip and a tile's header, the tint and glow of a tile, the projects of the list and their pick |
| admin | `GET /v1/me` for the grant, `GET /v1/admin/log?limit=200`, `GET /v1/admin/overview`, `DELETE /v1/admin/sessions/{id}` | the admin section of Settings |

Not used: `/v1/auth/*` (the token is pasted or scanned, never exchanged
for a cookie), `/v1/hosts/{host}/tree`,
`GET /v1/windows/...`, and the admin calls that mint or revoke tokens and
users.

## Security

- The token is stored only through `Vault`; the ciphertext is useless off
  the device. Backup and device transfer are off in the manifest.
- `Authorization: Bearer` on every request, never a URL parameter. No
  request, token or pane content is logged.
- HTTPS with the system trust store. The network security configuration
  allows cleartext only to `localhost` and `127.0.0.1`, and `HubUrl`
  refuses anything else before it is saved. A debug build alone also
  admits `10.0.2.2`, the emulator's route to the host it runs on, in both
  places.
- Bodies are read up to 2 MiB; JSON that does not fit the protocol is "The
  hub's answer made no sense", not a crash. Control characters and escape
  sequences are removed from everything shown; pane content keeps only
  SGR (colour and attribute) sequences, which are parsed as bounded
  integers and never interpreted beyond that.
- Typed text loses control characters and is capped at 4096 bytes; keys
  come from the protocol's fixed list. A read-only pane has no input bar.
- Redirects are not followed, so a proxy cannot send the token elsewhere.
- Dependencies: AndroidX core, activity, lifecycle, Compose BOM 2024.12.01,
  Kotlin coroutines, CameraX 1.4.1 and ZXing core 3.5.3 (both for scanning
  the connect code only), Play services wearable 18.2.0 (the Data Layer),
  all pinned in `app/build.gradle.kts`; the watch's are listed in
  [features/watch.md](features/watch.md). JSON is the platform's `org.json`.
