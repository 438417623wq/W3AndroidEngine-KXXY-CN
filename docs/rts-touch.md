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
| Floating ball | Opens the control centre. Drag it anywhere; it snaps to the nearest edge on release, slides half off the edge when idle for three seconds, and shows a small amber dot while any key is still held down. |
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

Building placement needs **one** tap: the tap places the building foundation and confirms it in the same frame. If the
spot is illegal the ghost stays on the cursor, so you can tap again somewhere else instead of starting over.

## What a key can send

Each key on the layer is a binding: an action, optional modifiers, and a trigger.

- **Actions** — about 110 of them, in nine groups: common, letters, digits, function keys, arrow keys, symbols,
  numpad, mouse buttons and control groups. Control groups send `Ctrl+1`…`Ctrl+0` style actions, not the digit alone.
- **Modifiers** — Shift, Ctrl and Alt can be attached to any key, so `Ctrl+1` (bind a group), `Shift+1` (add to a
  group) and `Alt` (health bars) are single keys instead of two-finger chords.
- **Trigger** — how the key behaves when you touch it:

| Trigger | Behaviour | For |
|---|---|---|
| **Tap** | Presses and releases at once. | Attack, move, stop, hold, abilities, Esc, Tab. |
| **Latch** ("long press") | One tap holds the key **down** and lights the key; another tap releases it. | Shift, Ctrl, Alt, anything you want to hold while clicking elsewhere. |
| **Delay** | Fires only after the finger has rested for the set time (150–600 ms, step 50). | Keys that must not fire on a graze. |

Mouse buttons and the `L`/`R` switch cannot latch — a latched mouse button would click forever — so the editor greys
those triggers out for them.

### Latches are always visible and always undoable

A held key is a state the game keeps, so it must never be possible to forget one:

- the key stays lit in the accent colour while it is held;
- a small amber dot on the floating ball means "something is still held";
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
- tap a key to open its panel, which is split into three pages the way a desktop control editor splits a button:
  **behaviour** (action picker with nine scrollable groups in two rows, modifiers, trigger, hold time), **look**
  (shape, corner radius, five themes, colours for the resting and pressed states) and **picture** (text, icon or both,
  and the icon library);
- the icon library opens over the panel: thirty-six built-in pictures drawn as paths, plus the player's own imported
  ones on top. `Import picture` takes one from the gallery and puts it straight on the key; a long press on your own
  picture offers to delete it, and every key that wore it falls back to the picture its action suggests;
- the left/right switch wears the mouse button in force when its label is shown, and both buttons — the one in force
  lit, the other dimmed — when only the picture is shown;
- `↶` and `↷` take a change back or put it in place again, forty steps deep, and `Reset` on a key returns it to its
  defaults;
- add a key from the toolbar, delete with the bin, and `Done` to leave — leaving releases every latch;
- the panel can be dragged by its grip and pinched to scale between 0.7× and 1.6×, so it never covers the keys you
  are positioning.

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
