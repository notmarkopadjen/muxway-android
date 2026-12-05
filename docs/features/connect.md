# Connecting

The Connect screen is the first thing the app shows until a hub and a
token are stored, and the Settings screen afterwards. It holds the
**hubs** the phone knows, the form that adds or changes one, and the
preferences. For an admin token, Settings ends with the
[admin section](admin.md).

## Several hubs

A hub gathers hosts; a person with a hub at home and one at work has two
addresses and two tokens. The app keeps a list of hubs, each with its own
token in the Keystore, and talks to **all of them at once**: the pane
list shows every hub's panes, each hub under its own line, and panes of
two hubs open side by side. The decision of 2026-10-24 (one hub at a
time, hubs never mixed) was reversed by the owner on 2026-10-27, for
every client: see `docs/plans/2026-10-27-every-hub.md`. A single hub
looks as it always did. The `▸` marks a hub that has a token; a hub
without one says so and is listed nowhere until it gets one.

```
┌─ muxway ─┐  connect ──────────────── [panes]
─ hubs ─────────────────────────── + hub ─
▸ home   https://hub.example.com   [edit] [×]
▸ work   https://work.example.com  [edit] [×]
  lab    https://lab.example.com · no token  [edit] [×]
hub home
name   [home                       ]
hub    [https://hub.example.com    ]
token  [stored · paste to replace  ]
[scan code]  or paste a token from the hub's owner
[save and connect]
```

| Field | Meaning |
|---|---|
| name | `a-z`, `0-9`, `-`, up to 32; from the host when left empty (`hub-example-com`). |
| hub | The hub's URL. `https://` is assumed when the scheme is missing. |
| token | Pasted once, then kept in the Keystore under the hub's own id. The field is a password field and is empty after saving; the hint says `stored`. |

**save and connect** checks the URL and the name, stores the token when
one was pasted, and opens the pane list, where the hub now has its
panes. **edit** puts a hub in the form; **+ hub** empties it for a new
one. **×** removes a hub and its token; the others go on. **scan code**
opens the camera for a connect code (below), which adds the hub it names
with its token, or, for a hub already in the list, asks whether the new
token replaces the stored one.

Inside the app a pane is known by its **key**, `<hub id>:<address>`, so
two hubs' panes never collide and every request goes to the hub the
pane came from with the address that hub knows. The key never reaches a
hub. A link or a watch row with a bare address means the first hub,
which keeps links from before working.

```mermaid
flowchart TD
    S[save and connect] --> U{URL and name ok?}
    U -- no --> E1[message under the form]
    U -- yes --> T{token pasted?}
    T -- yes --> V[Vault.store id: AES-GCM, Keystore key]
    T -- no, one stored for the hub --> W
    T -- no, none --> E2[Paste a token]
    V --> W["a client for the hub; its listing and events join the others"]
    W --> P[Panes: every hub]
    R[× on a row] --> D["Vault.clear id; its panes leave the list"]
```

A hub that refuses its token has that token forgotten, and the Connect
screen says which hub; the other hubs stay listed. Only with no token
left at all does the app start on the Connect screen.

An install from before the list keeps its one hub under a fixed id, and
the token stored before moves under that id the first time it is asked
for.

## Preferences

| Field | Meaning |
|---|---|
| every | Seconds between reads of an open pane, 1 to 60. |
| lines | Lines fetched per read, 10 to 2000. |
| text | Text size in sp, 6 to 24. |
| theme | `amber` (phosphor on black, the default), `green`, `paper` (dark on light). |
| block screenshots | Sets `FLAG_SECURE` on the pane screen: no screenshots, no thumbnail in recents. Off by default. |
| assume a hardware keyboard | The input field takes focus without raising the on-screen keyboard; `abc` in the pane view's top row brings it up. The input connection stays, so dictation keyboards keep working. Off by default. |
| effects | Glow, scanlines, vignette, power-on and pulses (see [look](look.md)). On by default. |
| reflow | In a pane nothing may size, reflow long rows to the screen instead of scaling the pane's width. Off by default. |
| names | In a writable shell pane on a host with preview roots, the names of the pane's directory on its screen are links (see [shell helper](shell-helper.md)). On by default. |
| suggest | While a shell pane is typed into, the rest of a known line is drawn dim after the text, for a tap or a swipe right to take (see [shell helper](shell-helper.md), the ghost word). On by default; off for a host shell that draws its own. |
| forget | Empties the lines sent to shells from this phone (the command row's recent lines and the ghost word's pool). Removing a hub empties them too. |
| a file opens with | What a tap on a file's name does: `preview` (the file sheet, the default), `cat` (types `cat -- 'name'` and Enter), `command` (types the person's own command, `{}` standing for the quoted name, the name after it without one). |
| watch and notifications | Follow the panes of every hub in the background: a notification when one waits, the board to a paired watch (see [notifications](notifications.md) and [the watch](watch.md)). Off by default. |
| notification text | Send what a pane said to the notification shade and the watch, not only its kind and name. Off by default. |
| speak | Say in the headset what a pane needs when it starts to wait, with a toggle per kind and one for the phone's loudspeaker (see [the ear](ear.md)). Needs watch and notifications. Off by default. |

**save settings** keeps them and returns to the panes. **help** beside
it opens the help sheet: every gesture and key of the list, the strip,
the tiles, the body, the line and the keys, in the guideline's order.

## The connect code

Typing a token on a phone is error-prone, so the hub's owner can print it
as a QR code instead:

```sh
muxway hub token create --name phone --read 'alice-laptop/*' \
    | scripts/connect-qr.py https://hub.example.com
```

`scripts/connect-qr.py` needs only Python 3. It takes the token from
stdin (the first `mxt_…` word) or as a second argument, and draws the code
with block characters in explicit white on black, so it scans from any
terminal theme. The code holds

```
muxway://connect?hub=https://hub.example.com&token=mxt_…
```

with the values percent-encoded; unknown fields are ignored. Any client or
the hub itself may print the same payload.

In the app, **scan code** on the Connect screen asks for the camera
permission, shows the preview and decodes frames on the device (CameraX
and ZXing). The first connect code seen goes through exactly the checks a
typed URL and token go through, is stored as a new hub named from its
host (or as the token of the hub already listed under that URL), and the
pane list opens. When that hub has a token already, the screen asks:
**replace it** stores the scanned one, **keep it** switches to the hub
with the one it has. Other codes show "That is not a muxway code" and
scanning goes on.

```mermaid
sequenceDiagram
    participant O as Owner's terminal
    participant P as Phone
    participant H as Hub
    O->>O: token create | connect-qr.py https://hub.example.com
    P->>P: scan: frames -> ZXing -> Setup.parse -> HubUrl.check -> Vault.store
    P->>H: GET /v1/panes, Authorization: Bearer
    H-->>P: panes
```

## URL rules

- `https` is required.
- `http` is accepted only for `localhost`, `127.0.0.1` and `::1`. A
  debug build also takes `10.0.2.2` (the emulator's route to its host);
  a release build does not. A hub without TLS on a development machine is
  reached with `adb reverse tcp:7600 tcp:7600` and `http://127.0.0.1:7600`.
- No user name, query or fragment in the URL.

## Security considerations

- A token can type into a shell. Each hub's token is encrypted with a key
  that never leaves the Android Keystore and the ciphertext lives in
  app-private storage that is excluded from backup, one entry per hub id;
  removing a hub deletes its entry. The list of hubs itself holds names
  and URLs only, each URL checked by the same rules as a typed one when it
  is read back. Anyone who can unlock the phone and
  open the app can use it, so: a token per phone, scoped to the panes it
  needs, read-only unless typing is the point, revoked when the phone is
  lost.
- A refused token (`401`: wrong, expired or revoked) is final, so the app
  deletes that hub's token, keeps the hub in the list, comes back to this
  screen and says so. Nothing retries a
  refused token: every retry would count towards the hub's lockout of the
  phone's network (ten failures in ten minutes lock it for ten minutes,
  which the app reports as "Too many failed logins from this network").
- The token is never shown after saving, never logged, never part of an
  error message.
- A connect code is the token: whoever photographs the terminal has it,
  as with the printed token. The script prints the code only. A scanned
  payload is untrusted input: only `muxway://connect?` is accepted,
  percent-decoding rejects broken escapes and invalid UTF-8, and hub and
  token pass the same rules as typed ones, so a code cannot point the app
  at a plain-`http` hub on the internet. A code never replaces a stored
  token on its own: for a hub already listed the person is asked first. The camera is used on the Scan
  screen only; frames are decoded in memory and dropped.
