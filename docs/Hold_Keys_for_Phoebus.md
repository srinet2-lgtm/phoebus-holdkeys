# Hold Keys for Phoebus: Hold a Key to Drive a PV on Any Display

**Scope:** the Java package `holdkeys` (built into `holdkeys.jar`) and its display script `scripts/hold_keys.py`. With them, any Phoebus display can make a key work like a hold-to-run button: a PV is "on" while the key is held and "off" when it is released.

## 1. What it adds to Phoebus

Phoebus display widgets react to the mouse, and display scripts cannot see the keyboard. So Phoebus has no way to say "while the operator holds this key, keep this PV on". This package adds that, without changing Phoebus:

- Any key, or several keys, can drive any PV. Several keys can be held at once, each driving its own PV.
- You choose what is written on press and on release: numbers or text, for example 1 and 0, or `"Jog"` and `"Stop"`.
- While a key is held, the "on" value is written again at a fixed interval. With a timeout on the IOC side (§5), the action stops by itself if Phoebus, the window or the network goes away while a key is down.
- Focus loss releases every key. Typing in a text field and shortcuts with Ctrl, Alt or Cmd never trigger anything.
- It is configured with display macros only.

## 2. Quick start

1. **Put the jar on the Phoebus class path.** Build it with `./build.sh /path/to/phoebus/lib`, then start Phoebus with `-cp /path/to/phoebus/product-X.jar:/path/to/holdkeys.jar org.phoebus.product.Launcher ...` in place of `-jar product-X.jar`. `run_phoebus.sh` does this. On Windows, separate the two jars with `;`.
2. **Attach the script to a widget.** In the display, add a Label (it can be invisible), and in its Scripts property add `hold_keys.py` (path relative to the display, for example `../scripts/hold_keys.py`). Give the script these PVs, in this order:
   - PV 0, a trigger, for example `loc://hold_keys_trigger(1)`, with "Trigger script" ticked.
   - PV 1, 2, ..., the PVs the keys write, with "Trigger script" **not** ticked.
3. **Set the macros** on the display or on that widget. At least `HOLD_KEYS`, for example `UP=1; DOWN=2`.

Open the display, click it once so it has the keyboard focus, and hold a key. The Phoebus log shows `Hold keys installed: hold_keys [UP=1; DOWN=2] on=1 off=0 every 200 ms`.

The same script in the display file:

```xml
<widget type="label" version="2.0.0">
  <name>keys</name><x>0</x><y>0</y><width>1</width><height>1</height>
  <text></text><visible>false</visible>
  <scripts>
    <script file="../scripts/hold_keys.py">
      <pv_name>loc://hold_keys_trigger(1)</pv_name>
      <pv_name trigger="false">$(P)Up</pv_name>
      <pv_name trigger="false">$(P)Down</pv_name>
    </script>
  </scripts>
</widget>
```

## 3. Macros

| Macro | Default | Meaning |
|---|---|---|
| `HOLD_KEYS` | (none: nothing is installed) | The key map. Entries are separated by `;` or new lines. Each entry is `KEYS=PV`. KEYS is one or more key names separated by spaces (§4). PV is the index of a script PV (1, 2, ...) or the name of one of the script's PVs, with or without `ca://` or `pva://`. Examples: `UP=1; DOWN=2`, `COMMA LESS=3`, `F5=ca://LINAC:Fire`. |
| `HOLD_ON` | `1` | Value written when a key goes down, and again every `HOLD_MS`. A number, or text such as a bo state name. |
| `HOLD_OFF` | `0` | Value written when the key goes up, when the window loses focus, and when the display is closed. |
| `HOLD_MS` | `200` | While a key is held, write `HOLD_ON` again every this many ms. `0` turns this off, so the PV is written once per press. |
| `HOLD_ID` | `hold_keys` | A name for the key set. Give each key set its own name if one display has more than one (§6). |

Macros can be set on the display (Display, Macros), on an embedded display widget, or on the script's own widget. The widget's value wins.

## 4. Key names

Keys are JavaFX `KeyCode` names, in any letter case. Common ones:

| Keys | Names |
|---|---|
| Letters and digits | `A` ... `Z`, `DIGIT0` ... `DIGIT9`, `NUMPAD0` ... `NUMPAD9` |
| Arrows and paging | `UP`, `DOWN`, `LEFT`, `RIGHT`, `PAGE_UP`, `PAGE_DOWN`, `HOME`, `END` |
| Function keys | `F1` ... `F12` |
| Punctuation | `COMMA`, `PERIOD`, `LESS`, `GREATER`, `MINUS`, `PLUS`, `EQUALS`, `SLASH`, `SEMICOLON` |
| Others | `SPACE`, `ENTER`, `INSERT`, `DELETE`, `BACK_SPACE` |

The full list is in the JavaFX documentation for `javafx.scene.input.KeyCode`. An unknown name is reported in the Phoebus log and skipped.

Two points about keyboard layouts:

- On most keyboards `<` is Shift and the comma key, and JavaFX reports it as `COMMA`. On some it is `LESS`. List both (`COMMA LESS=3`) and it works everywhere.
- Shift is allowed, so keys that need Shift work. Ctrl, Alt (Option on a Mac) and Cmd are not: a press with one of them down is ignored, so Ctrl+C or Cmd+W still do what they normally do.

## 5. The IOC side: stop safely

A key release can be lost: the operator closes the window, Phoebus stops, or the network drops while a key is held. The package helps in two ways. It writes "off" on focus loss and on display close. And while a key is held it writes "on" again every `HOLD_MS`. Use that on the IOC side: make the record go back to "off" by itself if the writes stop for a little longer than `HOLD_MS`.

For a `bo` record, the `HIGH` field does this:

```
record(bo, "$(P)Up") {
    field(ZNAM, "Idle")
    field(ONAM, "Held")
    field(HIGH, "0.6")     # back to 0 if not written 1 again within 0.6 s
    field(PINI, "YES")     # start at 0, not undefined
}
```

With `HOLD_MS` = 200, `HIGH` = 0.6 allows two lost writes before the IOC stops on its own.

When the thing you want to drive is not a bo, put such a bo in front of it and link it through. For example, to jog a motor record forward only while a key is held:

```
record(bo, "$(P)JogF-Hold") {
    field(HIGH, "0.6")
    field(PINI, "YES")
    field(OUT,  "$(M).JOGF PP")   # 1 starts the jog, 0 (also from HIGH) stops it
}
```

Then map the key to `$(P)JogF-Hold`, not to the motor field.

## 6. Several key sets on one display

Each script widget makes one key set. To have two sets with different values or intervals, add two script widgets and give each its own macros on the widget, including a different `HOLD_ID`. For example, one set with `HOLD_ON` 1 for jog keys, and one set with `HOLD_ON` `"Open"` and `HOLD_OFF` `"Close"` for a shutter key. A key should belong to only one set.

The same key set may be on many displays at once. Each window gets its own handler, and a handler only reacts to keys in its own window.

## 7. Demo you can run

![Demo screen](img/demo.png)

The demo is a small magnet-style panel: two groups of three simulated supplies (`examples/hold_keys_demo.bob` with the soft IOC `examples/hold_keys_demo.db`).

| Group | Step down | Step up |
|---|---|---|
| 1 | Z | X |
| 2 | `,` or `<` | `.` or `>` |

1. Build the jar once: `./build.sh /path/to/phoebus/lib`.
2. Start the IOC and the screen: `PHOEBUS=/path/to/phoebus ./run_demo.sh`. It needs `softIoc` on the PATH, or set `SOFTIOC=/path/to/softIoc`. It uses its own Channel Access port, 5196; set `DEMO_PORT` to change it.
3. Click a supply to select it. Click it again to clear it. Each group has at most one selected supply.
4. Hold a key. The selected supply steps 5 times a second until you let go. The jog button of the group turns green and shows `>` (up) or `<` (down); it shows `<>` when idle. Choose the step size with F, M or C (0.001, 0.01 or 0.1 A).
5. Hold X and `,` together: both groups step at the same time.

Close the Phoebus window to stop the demo and its IOC.

Test results with Phoebus 4.7.4 on macOS. A test program sent the key events to the screen:

| Check | Result |
|---|---|
| X held 1 s, medium step | A1 stepped up, 0.01 A at a time |
| X and `,` held together | A1 went up and B1 went down at the same time |
| X released, `,` still held | A1 stopped, B1 kept going |
| All released | Nothing moved any more |
| Z held, then `>` held | A1 went down, then B1 went up |
| A2 clicked, X held | Only A2 moved |
| A2 clicked again (none selected), X held | Nothing moved |
| Coarse step, X held 1 s | A1 went up 0.5 A |
| X pressed in a value box; Ctrl+X | Nothing moved |
| Phoebus stopped while X was held | The IOC returned JogInc to Idle by itself and A1 stopped |

## 8. How it works

[design.md](design.md) has the class diagram, data flow and object flow diagrams, and every function. The package uses the Phoebus classes `Widget`, `DisplayModel` and `RuntimePV`, and was built against Phoebus 4.7.4 for Java 17.

## 9. Limits

- Keys work only while the Phoebus window has the keyboard focus. That is on purpose: an operator in another program must never jog a device by accident.
- A key is only noticed if Phoebus gets it. The operating system or a desktop shortcut may take some keys first, for example F11 or Cmd+Tab. Prefer plain letters, arrows and punctuation.
- Phoebus runs display scripts in Jython (Python 2 syntax). `hold_keys.py` only calls Java, so the Jython version does not matter.
- The "on" value is written again every `HOLD_MS` for as long as the key is held. At 200 ms this is 5 writes a second per held key, which is no load for Channel Access.
- Keys are ignored in text fields, but not in an editable drop-down list, such as the zoom box in the Phoebus toolbar. Click the display again after using one.
