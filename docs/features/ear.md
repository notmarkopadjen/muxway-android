# The ear: the phone says what a pane needs

With **speak** on, the phone tells you in your headset when a pane
starts to wait: its name, what it wants, a question's choices. One
earbud in, the phone in a pocket, nothing to look at. It is the first
part of voice in muxway
([muxway#422](https://github.com/notmarkopadjen/muxway/issues/422)):
the phone is the ear, and for now it only speaks.

The lines come from the same service and the same listing as the
[notifications](notifications.md), so the ear needs **watch and
notifications** on. The phone's own speech engine says them; muxway
runs no model and nothing new is asked of the hub.

| What happens | Said |
|---|---|
| a pane asks a question | `deploy asks: deploy to staging? Yes, or no.` |
| a pane wants a permission | `deploy wants a permission: run make test.` |
| a pane is done | `deploy is done.` and its notice's text, if any |
| a pane is idle (off by default) | `deploy is idle.` |
| the same wait, listed again | nothing |
| a pane parked for [later](notifications.md#later) | nothing |
| a hub's first listing after the ear is switched on, with panes waiting | one line: `Two panes wait.` |
| more than four start to wait at once | the four that waited longest, then `And three more wait.` |

The name is the pane's tab name, as every client shows it. The lines are
English, said by an English voice of the phone's default engine.

## Settings

Under **watch and notifications**:

- **speak** (off): say in the headset what a pane needs.
- **question, permission, done, idle**: which kinds are said; the first
  three are on.
- **also on the phone's loudspeaker** (off): without it the ear speaks
  only while a wired or Bluetooth headset is the output.

While the ear is on, the ongoing notification *following panes* has a
second action, **hush**: it stops the line and forgets the ones that
wait.

## When it says nothing

- No headset is the output and the loudspeaker is not allowed.
- A call is on, or rings.
- The loudspeaker is allowed but the phone's ringer is silent or on
  vibrate.
- The phone has no English voice that speaks without a network. The
  setting says so once the service has asked the engine. Install one in
  the system's text-to-speech settings.
- The headset is pulled while a line is said: the line stops and the
  rest is forgotten.

What was not said is not said later: a line is news for a minute, eight
wait at most.

On the loudspeaker a notice's text is said only with **notification
text** on, as on the lock screen; in a headset it is always said.

```mermaid
sequenceDiagram
    participant H as Hub
    participant S as AttentionService
    participant P as Speech (protocol module, pure)
    participant K as Speaker
    participant T as The phone's speech engine
    participant E as Earbud
    S->>H: GET /v1/events?wait=30, then GET /v1/panes
    H-->>S: panes with attention
    S->>K: may a line be said, and through what?
    K-->>S: headset, loudspeaker, or no and why
    S->>P: the board, what was seen before, the kinds switched on
    P-->>S: lines, bounded and plain
    S->>K: say(lines)
    K->>T: speak, other audio ducked
    T->>E: "deploy asks: deploy to staging? Yes, or no."
```

```mermaid
stateDiagram-v2
    [*] --> Off
    Off --> Ready: speak on, the service runs, a voice on the phone
    Off --> Mute: speak on, no voice on the phone
    Ready --> Speaking: a line, the output allowed
    Ready --> Ready: a line, no headset or a call (dropped)
    Speaking --> Ready: the line ends, the other audio comes back
    Speaking --> Ready: hush, or the headset is pulled
    Ready --> Off: speak off, or the service stops
    Mute --> Off: speak off
```

## Security considerations

- **Who can make the phone speak.** Whoever can raise a notification on
  a pane this phone follows: a process in that pane, as for the shade,
  or the hub. It gets one line of at most 40 characters of name and 200
  of text, once per change of the pane's kind or time. Nothing is
  written anywhere; no grant grows.
- **What reaches the engine.** `Speech` (`protocol/.../Speech.kt`)
  filters name, text and choices to printable text, keeps letters,
  digits and plain punctuation and turns everything else into a space:
  no markup, no escape sequence, no mark that turns the reading
  direction. The engine gets text, never SSML. A list of choices that
  the hub itself would refuse is not said.
- **Pane text stays on the phone.** The line goes to the phone's speech
  engine, another app. Only a voice that needs no network is used; with
  none the ear says nothing.
- **Overhearing.** A headset by default; the loudspeaker is the owner's
  choice, and there the notice's text needs the notification-text
  setting. Never during a call. Pulling the headset stops the speech
  before the loudspeaker gets it.
- **Flooding.** Four panes per listing and a count, eight lines in the
  queue, a minute's life per line, hush.
- **Permissions.** None new; the manifest names the speech service in
  `<queries>` so Android 11 and later let the app find the engine. No
  microphone here.
- **Logged.** Nothing: no line, no name, no address.
