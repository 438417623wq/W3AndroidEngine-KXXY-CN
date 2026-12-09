# RTS touch overlay

A third control scheme for Android, next to **Native mouse and keyboard** and **Native touch**. It is built for the
way a real-time strategy game is played — hotkeys, control groups, Shift and Ctrl combinations, box selection and
building placement — on a screen that has no keyboard.

The native touch scheme stays as it was: it is meant for campaign and casual play, where dragging the map and
tapping a target is enough. The RTS overlay is for players who want the command card, the hero abilities and the
control groups within reach of a thumb.

Everything below is in `core/src/com/etheller/warsmash/input/touch/` (shared logic and input) and
`android/src/com/etheller/warsmash/android/Rts*.java` (the views).

## What you see

| Part | What it does |
|---|---|
| Floating ball | Opens the control centre. Drag it anywhere; it snaps to the nearest edge on release, and after three idle seconds it slides most of the way off the edge, the mark fading as two grip bars take its place. The mark says which scheme is running — crossed swords for RTS, a finger for touch, a mouse for the native scheme; an RTS ball also carries the mouse button a tap sends as a corner badge, and a small amber tag with a lock counts the keys still held down. Its ring turns amber while the panel or the editor is open, and the ball shrinks under a press and grows while it is dragged, so it says what it is doing without a word. |
| Key layer | Up to 16 keys drawn over the game, each one a real key press into the engine. Drag them where your thumbs rest; the layout is per scheme and is saved with the device. |
| Control centre | Scheme switch, mouse click side, held-key list, native widget toggles, key layer switches, and the tuning sliders. |
| Key editor | Add, move, resize, copy and delete keys, and choose what each one sends. |

## Control centre

- **Scheme** — `Native mouse and keyboard` / `Native touch` / `RTS`. Switching takes effect inside a running game;
  no restart, no reload of the map. Any key still held down is released when you switch.
- **Mouse click** — `L` / `R`: which button a single tap on the map sends. The same switch exists as a key on the
  layer, so it can be flipped without opening the panel.
- **Held keys** — the keys that are currently latched, with one `Release all` button. Hidden when nothing is held.
- **Native widgets (RTS only)** — hide the engine's own control group bar and its on-screen Shift button, because the
  key layer replaces both. Hiding them also removes their invisible touch areas.
- **Key layer** — show or hide the layer, pick the layout, open the editor.
- **Tuning, live while you drag** — pan speed `0.50×–2.00×`, hold time before a drag becomes a box selection
  `120–500 ms`, and view zoom `0.60×–3.00×`. The zoom pulls the eye back along its own line of sight, so the map's own
  distance is untouched and scripts still read the camera field they always read; a two-finger pinch writes the same
  value.
- **Picture** — `Fill`, `16:9`, `16:10` or `4:3`. Only the world viewport is narrowed and the leftover is painted
  black; the interface keeps the whole screen, because its layout comes from proportions of the screen. A change
  mid-game re-lays the view without a restart. `Render resolution` `100% / 85% / 75% / 60% / 50%` only ever lowers what
  the graphics options already chose.
- **Vibration** — off, light, medium, strong. A tap buzzes briefly, a latch buzzes on press and again, shorter, on
  release; a phone without a motor ignores it.
- **Layout files** — export the current layout or all of them into `Download/Warsmash/rts`, share them, or copy them to
  the clipboard; importing reads a picked file or the clipboard, takes either a whole book or a single layout, and never
  overwrites an existing name.

## Gestures

| Gesture | Result |
|---|---|
| One finger drag | Pans the camera, scaled by the pan speed setting. |
| One finger press, wait, then drag | Box selection over your units. |
| One finger tap | Left click (or right click when the layer is switched to `R`). |
| Two taps on the same spot | Right click, for the common "move, then attack" and "buy, then use" pairs. |
| Two fingers | Pan and pinch zoom, as in the native touch scheme. |
| Tap a group button | Selects that control group; with Ctrl held it overwrites the group with the current selection, with Shift held it adds them; a hold on the button stores the selection too. |
| Shift and a unit or its portrait | Adds the unit to the selection, or takes it out again — the original's way of editing a group, finished with `Ctrl` and the group's digit. |

Building placement needs **one** tap: the tap places the building foundation and confirms it in the same frame. If the
spot is illegal the ghost stays on the cursor, so you can tap again somewhere else instead of starting over.

## What a key can send

Each key on the layer is a binding: an action, optional modifiers, and a trigger.

- **Actions** — about 110 of them, in nine groups: common, letters, digits, function keys, arrow keys, symbols,
  numpad, mouse buttons and control groups. Control groups send `Ctrl+1`…`Ctrl+0` style actions, not the digit alone.
  A bare group key selects the group, the same key with Ctrl overwrites it and with Shift adds to it, exactly as the
  keyboard does; the group can also be reached from the engine's own group bar, where a bare tap selects, a tap with
  Ctrl held overwrites and a tap with Shift held adds.
- **Modifiers** — Shift, Ctrl and Alt can be attached to any key, so `Ctrl+1` (bind a group), `Shift+1` (add to a
  group) and `Alt` (health bars) are single keys instead of two-finger chords. A key that is nothing but a modifier is
  a latch by nature — a tap and a release in one gesture is invisible to the game — and a group key fires once, so it
  cannot be locked.
- **Trigger** — how the key behaves when you touch it:

| Trigger | Behaviour | For |
|---|---|---|
| **Tap** | Presses and releases at once. | Attack, move, stop, hold, abilities, Esc, Tab. |
| **Latch** ("long press") | One tap holds the key **down** and lights the key; another tap releases it. | Shift, Ctrl, Alt, anything you want to hold while clicking elsewhere. |
| **Delay** | Fires only after the finger has rested for the set time (150–600 ms, step 50). | Keys that must not fire on a graze. |

Mouse buttons and the `L`/`R` switch cannot latch — a latched mouse button would click forever — so the editor greys
those triggers out for them. It greys the latch out for a group key too, because its digit is an event rather than a
state, and greys the tap and the delay out for a lone modifier, which only means anything while it is held.

### Latches are always visible and always undoable

A held key is a state the game keeps, so it must never be possible to forget one:

- the key stays lit in the accent colour while it is held;
- a small amber tag on the floating ball counts the keys still held;
- the control centre lists every held key by name with `Release all`;
- changing scheme, leaving the game, opening the key editor and pausing the app all release everything.

## Layouts

`Layouts` holds up to 16 named layouts: create, duplicate, rename, delete, switch. Switching applies immediately and
the keys are stored as fractions of the screen with sizes in dp, so one layout fits any resolution and survives
rotation. Layouts are saved as JSON in the app's preferences; a layout written by an older version is read as is
(the old `hold` trigger simply becomes a latch).

The default layout is twelve keys: `L/R`, `Shift`, `Ctrl`, `Q`, `W`, `E`, `Esc`, `Tab`, `1`, `Ctrl+1`, `Shift+1`, `A`.
Each key carries its own look and picture, so a layout reads the same on another phone. A layout written before keys
had pictures is read with them on; a letter key keeps its text either way, because no picture says "Q" better than "Q".

## Editor

`Edit key layout` turns the layer into a workbench:

- drag a key to move it, use the handles to resize it;
- tap a key to open its card — a small floating panel with two tabs, **properties** and **icons** — which places itself
  clear of the key it belongs to instead of covering it:
  - **properties** — what the key sends (type, action, and the modifier it presses with it), the word on it, its shape
    (circle, rounded, capsule, square), corner radius, size and opacity, five built-in themes plus a custom set of
    resting, border, label, pressed and pressed-label colours, whether it shows text, a picture or both, its trigger
    (`tap`, `latch for a moment`, `hold for a while` with its hold time), `Copy` and `Delete`;
  - **icons** — the icon library, inside the same card rather than in a window over the map;
- the icon library is a compact six-column grid: the player's own pictures first, each with a `×` that deletes it —
  every key that wore it falls back to the picture its action suggests — then thirty-six built-in pictures drawn as
  paths. Tap a picture and the key wears it at once, and the card stays up, so a row of keys can be given pictures one
  after another. `Gallery` takes one or more pictures at a time and puts the first on the key, the rest joining the
  library; `Auto` puts back the picture the action suggests. There is no search box and no category row: the whole set
  is one short grid, quicker to look through than to narrow down;
- the left/right switch has **two** pictures, one for the left state and one for the right, chosen separately. The key
  wears the picture of the state it is in, and when only the pictures are shown it draws both — the one in force full,
  the other dimmed. Setting one leaves the other alone, and a state that was never given a picture keeps showing the
  mouse button that state sends;
- `↶` and `↷` take a change back or put it in place again, forty steps deep, and `Reset` on a key returns it to its
  defaults;
- add a key from the toolbar, delete with the bin, and `Done` to leave — leaving releases every latch;
- the toolbar's gear opens the properties card for the selected key and folds it again on a second tap; the picture
  button does the same for the icons tab, and both buttons light while their page is up, so the bar says what is on
  screen. A tap on empty space folds the card away but keeps the key selected — the second tap on empty space is what
  lets go of it. A card of forty controls that shut on the first stray tap would cost more than it saves;
- the toolbar drags by its grip and stays inside the screen, so it can be moved off the key you are placing.

## Under the hood

- **Three modifier channels** (`VirtualModifiers`): finger, pen and key latch. The engine asks one place whether
  Shift, Ctrl or Alt is down, so a keyboard, a finger, the S Pen and a latched on-screen key all answer through the
  same door. `MeleeUIInput` reads it for Shift, Ctrl and Alt alike.
- **Cross-thread press queue** (`TouchInputRouter.pressKey` / `releaseKey` / `clickMouse`): the overlay runs on the
  Android UI thread, the engine on its own render thread, so key events are queued and applied by the engine at the
  start of a frame.
- **Minimum press duration**: the camera reads its pan keys once per frame. A tap-style press and release inside one
  frame would be invisible, so presses are held for a minimum (90 ms, 180 ms for the pan keys) and released later.
- **One-tap placement** (`RtsTouchAdapter.tap(x, y, pen, placeAtOnce)`): the ghost is placed and clicked in the same
  call, and the ghost is kept when the position is illegal.

## Limits

- The overlay only exists inside a game; the launcher keeps its own native views.
- The editor's labels and the control centre are Chinese only, like the rest of this fork's RTS additions.
- The key layer draws over the game but does not move with it: it is a fixed on-screen pad, not a world-space widget.
- `Delay` keys are for slow, deliberate presses; they add the set delay to every use.

## Tests

`core/test/com/etheller/warsmash/input/touch/` covers the parts that are testable without a device:

- `RtsKeyComboTest` — binding round trip, modifiers, the three triggers, waiting for a delayed key, a latched key
  staying down until it is released again, the pan keys being the ones the camera listens for, a held modifier being
  seen without any keyboard, older layout files, the action catalogue and the layout book;
- `RtsKeyLayoutTest` — hit testing, resolution independence and the JSON format;
- `StaticStateTest` — the new modifier fields are on its allow list.

The Android side (`RtsOverlay`, `RtsKeyView`, `RtsKeyEditor`, `RtsDialog`) is checked on devices:
`DebugKeyEditorActivity` in the debug source set opens the editor without starting a match.
