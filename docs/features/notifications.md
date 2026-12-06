# Notifications on the phone

With the **watch and notifications** setting on, the app follows the panes
of every hub it has a token for while it is closed and tells you when one waits: a question, a permission,
idle or done. The AI coding agent in the pane tells the hub through its
hooks (Claude Code, Codex, Gemini, Antigravity, Copilot, OpenCode), or
the host's watcher reads its screen, as the core's
[notifications](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/notifications.md)
describe; the app only shows what the hub reports. A question asked with
fixed answers carries its choices, and the phone answers it from the
shade, the tile, the [inbox](inbox.md) or the wrist.

```
┌─ muxway ────────────────────────────┐
│ ? question                     14:07 │
│ deploy · deploy to staging?          │
│ [yes]  [no]                          │
└──────────────────────────────────────┘
┌─ muxway ────────────────────────────┐
│ muxway · 2 waiting · 5 panes         │
│ [stop following]                     │
└──────────────────────────────────────┘
```

- One notification per pane that waits, in the channel **a pane waits for
  you**: the glyph and kind as title, the pane's name as text and, with the
  **notification text** setting on, what the pane said. It appears again
  when the kind or time changes and clears when the pane stops waiting. A
  tap opens that pane in the app through `muxway://open?pane=<address>`,
  behind the lock screen, so unlocking lands on it. A question with fixed
  answers carries them as actions, up to three (with more, the inbox has
  them all), only for a pane this phone may write to; a tap sends the
  choice from the service and the notification goes; a refusal takes its
  place for a few seconds.
- One ongoing notification, **following panes**, carries the service:
  how many wait, how many panes, or that there is no connection. Its
  action **stop following** switches the setting off, and so the watch
  shows `paused` until it is switched on again.
- Wear OS bridges these to a watch without the muxway watch app; with it,
  the [watch](watch.md) shows the board instead.
- With **speak** on, the same service says in the headset what starts
  to wait; see [the ear](ear.md). The ongoing notification then has a
  second action, **hush**.

```mermaid
sequenceDiagram
    participant H as Hub
    participant S as AttentionService
    participant N as Notification shade
    participant A as App
    loop while the setting is on
        S->>H: GET /v1/events?wait=30
        H-->>S: events, or empty after 30 s
        S->>H: GET /v1/panes
        H-->>S: panes with attention
        S->>N: post new waits, clear ended ones, update the summary
    end
    N->>A: tap: muxway://open?pane=h1:alice-laptop/work/0.0
    A->>A: View on that pane, of hub h1
```

The service starts when the setting is switched on, when the app opens
with it on, and after a reboot. One long poll runs per hub; the board
and the notifications are the union of what every hub says. It stops
with the setting, when every token is forgotten, and when the last hub
refuses its token (a refusal, as in the app, forgets that hub's token;
the summary says so, and the other hubs go on). The link a notification
carries names the pane by its key, `<hub id>:<address>`; a bare address
means the first hub. While the app is open it runs its
own poll as well; two held requests cost the hub nothing it minds.

Android 13 and later ask for permission to post notifications when the
setting is switched on.

## Later

Several agents call at once, and some of them can wait. **Later** is the
owner's own mark on a pane, kept by the host's agent beside the pane's
attention, so every client sees it (the core's
[notifications](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/notifications.md#later)).
On the phone a parked pane is the lens's fourth state, [later](lenses.md),
and **minimise** is the way into it from a tile: `_` on the header parks
the pane, its tile leaves and its tab leaves the strip for the
**minimised row** above the keys, with `☾` and the glyph of what waits
underneath, dimmed (see [the pane view](pane-view.md)); the pane list
keeps its row in place with the mark; the [inbox](inbox.md) lists it
last and counts it with the rest. Nothing calls for it: no notification
is posted, the watch shows a quiet row with the moon, the face and the
complications count it as done. A notification that arrives while the
pane is parked leaves it parked; the row's tab shows the kind's glyph
after the moon (`☾ · !`), the inbox row says `later · permission`, and
where a parked pane is still a tile (a reader's) its header shows the
kind under the word, the name in italics (`☾ later · ! permission`).

```
[☾ Claude · fixing the build] [☾ · ! logs]     ← the minimised row
```

- **Parking.** `_` on a tile's header parks the pane with `POST
  /v1/panes/{address}/later {"later": true}` and takes the tile out; it
  is dim on a pane the token cannot write and where the host's agent is
  older than the mark (`hosts[].later` false). On the watch the reply
  menu's *☾ later* / *☾ wake* sends the same through the phone's gate,
  as an answer goes. A pane parked from any other client, a script or
  the MCP tool leaves the phone's tiles for the row within a listing.
- **Waking.** Coming back to the pane wakes it: a tap on its tab in the
  row sends `{"later": false}` and brings it back as a tile; opening it
  from the pane list, the inbox, the add menu, a selection or a
  `muxway://open` link does the same, for a writable pane on a host that
  parks. Typing into it, an answer and a mail wake it on the host, as
  they clear the attention. A reader sees the row and the marks and
  cannot move them. A swipe across the pane view never reaches a parked
  pane, which is the row's and not the strip's.

```mermaid
stateDiagram-v2
    [*] --> Awake
    Awake --> Later: _ on the header, the watch's menu, another client
    Later --> Awake: a tap on the row's tab
    Later --> Awake: opened from the list, the inbox, the add menu, a link
    Later --> Awake: wake in the watch's menu
    Later --> Awake: typing, an answer, a mail (the host clears it)
    Later --> Later: a notification arrives, the glyph shows after the moon
```

## Questions with fixed answers

A process in a pane can ask its owner something with `muxway ask --text
"deploy to staging?" --choice yes --choice no` on the host and wait for
the pick (the core's
[notifications](https://github.com/notmarkopadjen/muxway/blob/main/docs/features/notifications.md#questions-with-fixed-answers)).
The question reaches the phone as a `question` whose `attention` and
event carry `choices`; the app reads them only when they fit what the hub
itself allows (two to eight, each 1 to 40 printable characters without
`|`) and shows them as buttons wherever the pane's state shows: on the
tile's header after the word, in the inbox row, on the notification, and
first in the watch's reply menu. A tap sends `POST
/v1/panes/{address}/answer {"choice": …}` with the choice exactly as the
listing carried it: nothing is typed into the pane, the answer goes to
the asking process, and the attention goes with it, so the pane is
listed again at once. The buttons are dim on a read-only pane and while
an answer is on its way; `409 no_question` reads *nothing waits there
any more*, `400` *the hub refused the request*.

```mermaid
sequenceDiagram
    participant P as muxway ask (in the pane)
    participant H as Hub
    participant S as AttentionService
    participant N as Notification
    participant A as App
    P->>H: question, choices [yes, no]
    H-->>S: event with choices (long poll)
    S->>N: ? question · deploy, with the actions yes and no
    N->>S: tap yes
    S->>S: in the last listing, writable, offered?
    S->>H: POST /v1/panes/alice-laptop/work/1.0/answer {"choice":"yes"}
    H-->>S: 204
    S->>N: dismiss
    H-->>A: next listing, no attention
```

## Security considerations

- The service uses the app's `Api` and the token from the Keystore vault,
  and logs nothing: no text, no address, no token.
- The later mark is a write with the rules of an answer: the hub checks
  the write grant and the pane's mark, the host checks them again. The
  body is one boolean the app builds itself; nothing is typed and nothing
  reaches the pane's process. The watch's request passes the phone's gate
  (listed, writable, the owner's permission, the rate limit) before the
  hub sees it. The app shows a parked pane as the hub lists it, never on
  its own guess, so a refused parking changes nothing.
- An answer is a write with the rules of input: the hub checks the write
  grant and the pane's mark, the host checks the choice against the list
  it gave. The app offers a button only on a writable pane and sends the
  choice as the hub listed it, never edited. The notification's action
  names the pane and the choice in an explicit intent to this app's own
  service, which re-reads both against its last listing before anything
  leaves the phone; another app cannot turn it into a write.
- Choices from the hub are capped and filtered on parse, so a hostile hub
  cannot draw a button of arbitrary length or control characters; a list
  that does not fit is dropped and the question shows without buttons.
- Notification text is off by default: the lock screen is readable by
  others. Kind and pane name are the hub's, already filtered to printable
  text.
- The tap action is the app's own link, validated like any other; see
  [the watch](watch.md#security-considerations).
