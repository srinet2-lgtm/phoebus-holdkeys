# Hold Keys for Phoebus

Hold a key to keep an EPICS PV on; release it to set it off. Works on any [Phoebus](https://github.com/ControlSystemStudio/phoebus) display, without changing Phoebus.

Phoebus widgets react to the mouse, and display scripts cannot see the keyboard. This small Java package adds hold-to-run keys, for example to jog a motor or step a set point.

- Several keys can be held at once, each driving its own PV.
- While a key is held, the "on" value is written again every 200 ms (adjustable), so the IOC can stop by itself if Phoebus or the network goes away.
- Losing window focus releases every key. Typing in text fields and Ctrl/Alt/Cmd shortcuts are ignored.
- Everything is set with display macros.

## Try the demo

![Demo screen](docs/img/demo.png)

Two groups of simulated supplies, jogged from the keyboard:

| Group | Step down | Step up |
|---|---|---|
| 1 | Z | X |
| 2 | `,` or `<` | `.` or `>` |

You need Java 17 or later (JDK), Phoebus, and `softIoc` from EPICS base on your PATH.

```bash
export PHOEBUS=/path/to/phoebus        # the folder holding product-*.jar
./build.sh $PHOEBUS/lib                # compiles, runs the self test, writes holdkeys.jar
./run_demo.sh                          # starts the demo IOC and opens the screen
```

Click a supply to select it, then hold a key. The single jog button of each group shows `>` while stepping up and `<` while stepping down. Hold X and `,` together to jog both groups at once. Close the window to stop the demo.

## Use it on your display

1. Start Phoebus with `holdkeys.jar` on its class path, as `run_phoebus.sh` does.
2. Attach `scripts/hold_keys.py` to any widget. PV 0 is a trigger, `loc://hold_keys_trigger(1)`; PVs 1, 2, ... are the ones the keys write, with "Trigger script" off.
3. Set the display macro `HOLD_KEYS`, for example `UP=1; DOWN=2`.
4. Give the IOC record a timeout, such as `HIGH` = 0.6 on a `bo`, so that a lost key release cannot leave it on.

The full guide is [docs/Hold_Keys_for_Phoebus.md](docs/Hold_Keys_for_Phoebus.md): macros, key names, IOC patterns and limits. [docs/design.md](docs/design.md) explains the code, with class, data flow and object flow diagrams.

## Safety

This is an operator convenience, not a safety system. Keep limits and interlocks in the IOC or the hardware.

## Files

| Path | What it is |
|---|---|
| `src/holdkeys/` | The Java package |
| `test/holdkeys/` | Self test, run by `build.sh` |
| `scripts/hold_keys.py` | Display script that installs the keys |
| `examples/` | Demo screen and soft IOC database |
| `run_demo.sh` | Starts the demo IOC and screen |
| `run_phoebus.sh` | Starts Phoebus with the jar on its class path |
| `docs/` | Guide, design and diagrams |

## Licence

MIT, see [LICENSE](LICENSE).
