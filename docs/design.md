# Design of Hold Keys

How the Java package `holdkeys` works inside: classes, data flow, object flow and every function. To use the package, read the [guide](Hold_Keys_for_Phoebus.md).

## 1. Classes

![Classes](img/classes.png)

- **KeyMap** and **Settings** only parse text.
- **HeldKeys** only keeps the set of held keys. It is generic (`K` for the key, `P` for the PV), so it can be tested with strings in place of `KeyCode` and `RuntimePV`.
- **TextFocus** tells whether the operator is typing: focus in a text field, or in an editable drop-down list, date picker or spinner.
- **HoldKeys** is the only class that knows about Phoebus, key events and PV writes.

Because of this split, the parts that are easy to get wrong (key parsing, two keys on one PV, auto-repeat) are tested without a screen.

## 2. Data flow

The diagrams use DeMarco notation: a box is an external entity, a circle is a process, a box open at the sides is a data store, and an arrow is data moving.

### 2.1 Level 0 (context)

![DFD level 0](img/dfd0.png)

### 2.2 Level 1

![DFD level 1](img/dfd1.png)

| No. | Process | Java | Outputs |
|---|---|---|---|
| 1 | Load key map | `HoldKeys.install`, `KeyMap.parse` | D1 key bindings; warnings to the Phoebus log |
| 2 | Filter key events | `HoldKeys.handle` | Key code of a bound key. A press counts only when no text field has focus and Ctrl, Alt and Cmd are up; a release always counts. |
| 3 | Track held keys | `HeldKeys.press`, `release` | D2 updated; (PV, on) on the first press, (PV, off) when the last key on that PV is released |
| 4 | Refresh held PVs | `HoldKeys.refresh`, `HeldKeys.active` | (PV, on) for each active PV, every `HOLD_MS` |
| 5 | Release all | `HoldKeys.releaseAll`, `close` | D2 cleared; (PV, off) for each PV that was active |
| 6 | Write PV | `HoldKeys.write` | The PV write to the IOC; failures to the log |

| Store | Java | Contents |
|---|---|---|
| D1 key bindings | `HeldKeys.bindings` | Built once at start-up: each key and its PV |
| D2 held keys | `HeldKeys.held` | The keys down right now, each with its PV |

## 3. Object flow

This UML activity diagram shows the objects (green notes) that pass between the actions (yellow boxes).

![Object flow](img/objflow.png)

**A. Start-up.** Phoebus runs `hold_keys.py` on a script thread and passes the widget and the PV array. `HoldKeys.install` reads the `HOLD_*` macros into a `Settings` object. `KeyMap.parse` turns the key map into `Binding` objects, and each key name becomes a JavaFX `KeyCode` mapped to its `RuntimePV`. The rest runs on the JavaFX thread: it finds the window's `Scene`, creates one `HoldKeys`, and adds it as a key filter and a focus listener.

**B. Key held.** If the key is bound, no text field has focus, and Ctrl, Alt and Cmd are up, `HeldKeys.press` returns the PV, which is written the "on" value. The operating system's auto-repeat presses return null, so they write nothing. Separately, the `Timeline` ticks every `HOLD_MS` and writes "on" again to every active PV.

**C. Key released, focus lost or display closed.** On release the PV is written "off", unless another held key still drives it. When the window loses focus, every active PV is written "off". When the display is closed or replaced, the next event or timer tick finds it, and `close` releases everything, stops the timer and removes the listeners.

**D. In the IOC.** A `bo` with `HIGH` goes back to 0 by itself when the writes of 1 stop. In the demo, `JogDir` works out the direction from `JogInc` and `JogDec`, and every 0.2 s a `calcout` adds or subtracts one step on the selected supply. The step size and rate belong to the IOC, not to the display.

## 4. Failure cases

| Risk | How it is handled |
|---|---|
| The key-release event is lost, Phoebus stops, or the network drops | No more "on" writes arrive, so a record with a timeout returns to 0 by itself. Without a timeout in the IOC, the PV stays on. |
| The window loses focus while a key is held | "off" is written to every active PV. |
| The operator types in a text field, editable list or spinner, or uses a Ctrl, Alt or Cmd shortcut | Key presses are ignored. |
| `holdkeys.jar` is missing | `hold_keys.py` logs a warning. The screen works, but the keys do nothing. |

## 5. Function reference

### 5.1 KeyMap

| Function | What it does |
|---|---|
| `parse(spec, pvNames, bad)` | Splits the map at `;` or new lines. Each entry is `KEYS=PV`. The PV is a script PV index, or a script PV name with or without `ca://` or `pva://`. Each key name (upper-cased) becomes one `Binding`. Bad entries go to `bad`. |
| `pvIndex(ref, pvNames)` | The index of the PV given by number or by name, or -1. |
| `bare(name)` | The PV name without its `xx://` prefix. |
| `Binding` | Holds a key name and a PV index. |

### 5.2 Settings

| Function | What it does |
|---|---|
| constructor | Stores the key map, the on and off values, the refresh period (0 = no refresh) and the key-set name (default `hold_keys`). |
| `fromMacros(keys, on, off, ms, id)` | Builds settings from macro texts. Defaults: on 1, off 0, 200 ms. |
| `value(text, default)` | The text as an Integer or Double if it is one, else as text (for example a bo state name). |
| `number(text, default)` | A whole number of ms, at least 0. It logs a warning and uses the default if the text isn't a number. |

### 5.3 HeldKeys&lt;K, P&gt;

| Function | Returns | What it does |
|---|---|---|
| `HeldKeys(bindings)` | | Keeps the key-to-PV map (D1). |
| `isBound(key)` | boolean | True if the key is in the map. |
| `press(key)` | PV or null | Adds the key to `held` and returns its PV. Returns null if the key isn't bound, or if it is already held (auto-repeat). |
| `release(key)` | PV or null | Removes the key from `held`. Returns its PV, or null if the key wasn't held or another held key still drives the same PV (for example `,` and `<`). |
| `active()` | `Set<P>` | Each PV that a held key keeps active, once, in press order. |
| `releaseAll()` | `Collection<P>` | Returns the active PVs and clears `held`. |

### 5.4 TextFocus

| Function | What it does |
|---|---|
| `isTyping(focusOwner)` | True if the focus is in a text field, or in an editable drop-down list, date picker or spinner. |

### 5.5 HoldKeys

| Function | Thread | What it does |
|---|---|---|
| `install(widget, pvs)` | Script | Reads the `HOLD_*` macros into a `Settings` and calls the next function. |
| `install(widget, pvs, settings)` | Script | Returns at once if this display already has this key set (flag `holdkeys_installed_<id>` in the display model). Builds the bindings with `KeyMap.parse` and `KeyCode.valueOf`, logs bad entries, and does nothing if no key is bound. Then, on the JavaFX thread, it finds the `Scene`. If the scene doesn't exist yet, it clears the flag so a later run can try again. It replaces an old handler left by a closed display, creates the new one, and adds the key filter and focus listener. |
| constructor | JavaFX | Stores the settings, scene and parent, creates `HeldKeys`, starts a `Timeline` that calls `refresh()` every `refreshMs` (none if 0), and creates the focus listener that calls `releaseAll()` when focus is lost. |
| `handle(event)` | JavaFX | If the display has closed, it calls `close()`. It ignores keys that aren't bound. A press is ignored while the operator is typing (`TextFocus`) or Ctrl, Alt or Cmd is down; otherwise it writes the result of `press` as "on" and consumes the event. A release writes the result of `release` as "off" and consumes the event. |
| `refresh()` | JavaFX (timer) | Calls `close()` if the display has closed. Otherwise it writes "on" to every PV in `keys.active()`. This feeds the IOC's timeout. |
| `releaseAll()` | JavaFX | Writes "off" to every PV returned by `keys.releaseAll()`. |
| `closed()` | JavaFX | True when the display's parent is no longer in this scene, which means the display was closed or replaced in the window. |
| `close()` | JavaFX | Releases all keys, stops the timer, removes the key filter and the focus listener, and removes itself from the scene's properties. |
| `write(pv, value)` | JavaFX | Does nothing for a null PV. Otherwise it writes the value and logs a warning, without throwing, if the write fails. |

## 6. Changing the code

1. Edit `src/holdkeys/`, and add a check to `test/holdkeys/SelfTest.java` if you change a plain Java class.
2. Run `./build.sh /path/to/phoebus/lib`. It stops if the self test fails.
3. Restart Phoebus and look for `Hold keys installed: ...` in its log.

To redraw a diagram: `dot -Tpng docs/img/dfd1.dot -o docs/img/dfd1.png`.
