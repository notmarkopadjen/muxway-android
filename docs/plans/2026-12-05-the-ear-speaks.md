# Feature: the ear speaks

> Issue [#133](https://github.com/notmarkopadjen/muxway-android/issues/133),
> its first part; the second part of
> [muxway#422](https://github.com/notmarkopadjen/muxway/issues/422).
> Builds on [notifications](../features/notifications.md): the same
> service, the same listing.

## 1. Goal

The owner wears one earbud and does something else. When a pane asks,
wants a permission or finishes, the phone says so in the ear: the
pane's name, what it wants, a question's choices. Nothing to look at.

Decided by the owner on 2026-12-05 (muxway#422): the Android app is the
ear; it speaks the hub's events with the device's own speech, and
muxway runs no model.

Out of scope, and why:

- **Listening**, the answer by voice, the concierge's answer read
  aloud. The second half of #133; it needs muxway#439.
- **Speaking on the watch or the glasses.** The phone is the ear.
- **A voice of our own, or a language picker.** The device's engine and
  its default voice.

## 2. Design

**Where.** `AttentionService` already follows every hub and ranks the
panes into a board after each listing. With the new setting on, each
board also goes to a `Speaker`, beside the notifier and the watch
bridge. So the ear needs the *watch and notifications* setting, and
its toggle sits under it.

**What is said.** A pure object in the protocol module, `Speech`,
compares each board with what it last saw, as the notifier does (a
pane's kind and time), and gives the lines to say:

| What happens | Said |
|---|---|
| a pane starts to wait with a question | `deploy asks: deploy to staging? Yes, or no.` |
| a permission | `deploy wants a permission: run make test.` |
| done | `deploy is done.` and its notice's text, if any |
| idle (off by default) | `deploy is idle.` |
| the same wait, listed again | nothing |
| a parked (later) pane | nothing |
| the first board after the service starts, with panes waiting | one line: `Two panes wait.` |
| more than four new at once | the four oldest, then `and three more wait.` |

The name is the pane's tab name, as every client shows it. A line is
bounded: the name to 40 characters, the text to 200, both through the
printable filter the app already uses, with what is not a letter, a
digit or plain punctuation turned into a space so a path or a box
character is not spelled out.

**How it is said.** `Speaker` wraps Android's `TextToSpeech`:

- **Only into a headset by default.** It speaks when a wired or
  Bluetooth headset is the output; a second toggle allows the phone's
  loudspeaker. On the loudspeaker the notice's text is said only when
  *notification text* is on, as on the lock screen; in a headset it is
  always said.
- **Never during a call**, and never while the phone's ringer mode is
  silent on the loudspeaker.
- **Over other audio** it asks for transient focus that lets the other
  app duck, as navigation does, and gives it back after the line.
- **A voice on the device.** It picks a voice of the default engine
  that needs no network; with none it says nothing, and the setting's
  line says why.
- **A queue of eight lines**; a line older than a minute when its turn
  comes is dropped. The ongoing notification gets a second action,
  **hush**, that stops the line and empties the queue.

**Settings**, all in app preferences, under *watch and notifications*:

- `speak` (off): *speak: say in the headset what a pane needs*
- `speak_kinds`: question, permission and done on; idle off
- `speak_loud` (off): *also on the phone's loudspeaker (bystanders hear it)*

```mermaid
sequenceDiagram
    participant H as Hub
    participant S as AttentionService
    participant P as Speech (pure)
    participant K as Speaker
    participant T as The device's speech engine
    participant E as Earbud
    S->>H: GET /v1/events?wait=30, then GET /v1/panes
    H-->>S: panes with attention
    S->>P: the board, what was seen before, the kinds switched on
    P-->>S: lines to say
    S->>K: say(lines)
    K->>K: headset? no call? a voice on the device?
    K->>T: speak, with ducking focus
    T->>E: "deploy asks: deploy to staging? Yes, or no."
```

```mermaid
stateDiagram-v2
    [*] --> Off
    Off --> Ready: speak on, the service runs, a voice on the device
    Off --> Mute: speak on, no voice on the device
    Ready --> Speaking: a line, the output allowed
    Ready --> Ready: a line, no headset or a call (dropped)
    Speaking --> Ready: the line ends, focus given back
    Speaking --> Ready: hush
    Ready --> Off: speak off, or the service stops
    Mute --> Off: speak off
```

## 3. Protocol and API changes

None. The app reads `GET /v1/events` and `GET /v1/panes` as before.

The core's `docs/ui-guideline.md` lists what is Android-only; the ear
gets a line there, in a pull request of its own in the core.

## 4. Security analysis

- **What an attacker gains.** Whoever can raise a notification on a
  pane the owner follows can make the phone say up to 240 characters in
  the owner's ear: a process in such a pane, as today for the shade. A
  hostile hub the same. Nothing is written anywhere and no grant grows.
- **Overhearing.** Speech is the lock screen's problem aloud. Hence the
  headset by default, the loudspeaker a choice of its own, and text on
  the loudspeaker only with *notification text*.
- **Text to another app.** The line goes to the device's speech engine.
  A voice that needs the network would send pane text off the phone, so
  only an on-device voice is used; with none, nothing is said.
- **Input across the boundary.** Name, text and choices come from the
  hub: filtered to printable, bounded, reduced to plain characters, and
  given to the engine as text, never as markup (no SSML).
- **Flooding.** Four lines per board, eight in the queue, stale lines
  dropped, hush; a pane that flaps says its line once per change of
  kind or time, as it posts once.
- **Permissions.** None new. A `<queries>` entry for the speech
  service, which Android 11 needs to find the engine. No microphone in
  this part.
- **Logged.** Nothing: no text, no name, no address, as the service
  logs nothing today.
- **Dependencies.** None; `android.speech.tts` is the platform's.

## 5. Privacy check

Fixtures use `alice-laptop`, `deploy`, synthetic questions. No real
host, person, pane content or secret in code, docs or tests.

## 6. Test plan

| # | Test | Kind | Expected |
|---|------|------|----------|
| 1 | a name and a text with control characters, escape sequences, bidi marks, SSML tags, box characters | unit | a plain line, none of them in it |
| 2 | a name of 500 characters, a text of 10 000, nine choices, a choice with `\|` | unit | bounded; the choices dropped as the app drops them elsewhere |
| 3 | fifty panes start to wait in one board | unit | four lines and a count |
| 4 | the loudspeaker without *notification text*; with it; the headset | unit | name and kind only; with text; with text |
| 5 | no headset and `speak_loud` off; a call in progress; no on-device voice | unit | nothing to say, the reason given |
| 6 | a question, a permission, done, idle | unit | the lines of the table; idle only when switched on |
| 7 | the same wait listed again; its time changes; its kind changes | unit | once; again; again |
| 8 | a parked pane; a pane that stops waiting and waits again | unit | nothing; said again |
| 9 | the first board with two waiting; with none | unit | `Two panes wait.`; nothing |
| 10 | a queue of nine; a line a minute old; hush | unit | eight kept; dropped; empty |
| 11 | settings round trip, defaults | unit | off, off, three kinds |
| 12 | the settings screen with the three toggles; a question asked in the test hub with speak on and a recording speaker in place of the engine | UI | screenshots `ear-settings`, `ear-question`; the recorded line is the question's |

The choice of output and the gate of test 5 are pure functions over
values the `Speaker` reads from the system, so they are tested without
a device.

**What cannot be run here.** The UI test needs a phone or an emulator;
this machine has none and the repository's CI runs the suite without
the UI run. I write it; it runs on your device. How it sounds in real
earbuds, and the ducking over music, only you can judge.

## 7. Documentation

- `docs/features/ear.md`: new, with both diagrams, the table of what is
  said and the security considerations.
- `docs/features/notifications.md`: a paragraph and a link.
- `docs/ARCHITECTURE.md`: the ear among the service's outputs.
- The core's `docs/ui-guideline.md`: the Android-only line.

## 8. Implementation steps

1. This plan.
2. `Speech` in the protocol module with its unit tests (1 to 10).
3. The settings and their toggles (11).
4. `Speaker`, the service's call, the hush action, the manifest's
   `<queries>`.
5. The UI test (12).
6. Docs of section 7; the core's line in its own pull request.

---

## Review (after implementation)

- [x] Diff matches the plan, deviations explained here
- [x] Security rules (AGENTS.md section 2) hold
- [x] Privacy check passed: `scripts/prepush-check.sh` clean and diff read
- [x] Docs and diagrams updated

Deviations:

- **A hub's first listing, not the service's first board.** The service
  follows one hub at a time, so the count line (`Two panes wait.`) is
  per hub: what a hub already had waiting when the ear came on is
  counted, and the service keeps what it saw across a restart of its
  polls, so opening the app does not say it again.
- **An English voice.** The lines are English, so the voice picked is an
  English one that is on the phone; a phone with only other voices says
  nothing and the setting says why.
- **The reason shows once the service asked the engine.** The settings
  screen does not start an engine of its own.
- **Pulling the headset** stops the line and empties the queue, and
  lines composed for one output are dropped when the output changes:
  text composed for the ear never reaches the loudspeaker. Not in the
  plan; needed for its promise about text.
- **Silent means the ringer is not on normal**, vibrate included, and
  only gates the loudspeaker.
- **The settings test (11)** is the kinds' round trip in `SpeechTest`;
  the booleans are stored like every other toggle.

## Test run

Local, 2026-12-05, `MUXWAY_UI=0 scripts/e2e.sh` against the core's main:
346 tests, 2 failed, both from before this change and both about the
core's new rule for a window fit
([#132](https://github.com/notmarkopadjen/muxway-android/issues/132)):
`s04e_aWindowLayoutNamesExactlyTheWindowsPanesAndMovingThemNeedsWriteOnAll`
and `f25_tilesThatAreEveryPaneOfAWindowFitItAsOneLaidOutAsTheTiles`.
The eleven tests of `SpeechTest` passed. The UI test
`theEarSaysWhatStartsToWait` compiles and has not been run: it needs a
device.
