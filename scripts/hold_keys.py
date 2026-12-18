# hold_keys.py - general "hold a key to keep a PV on" for any Phoebus display.
# The work is done in Java: src/holdkeys/HoldKeys.java (in holdkeys.jar).
# Phoebus runs display scripts only in Python (Jython) or JavaScript, so this
# file just hands the widget and PVs to the Java class.
#
# Use: attach this script to any widget (an invisible label is fine). Its PVs:
#   0  a trigger, e.g. loc://hold_keys_trigger(1)
#   1.. the PVs the keys write (mark them "trigger: no")
# Settings are display or widget macros:
#   HOLD_KEYS  key map, e.g.  UP=1; DOWN=2; COMMA LESS=3   (index or PV name)
#   HOLD_ON    value written on key press   (default 1)
#   HOLD_OFF   value written on key release (default 0)
#   HOLD_MS    re-write HOLD_ON every ms while held (default 200, 0 = never)
#   HOLD_ID    name of the key set, if one display has several (default hold_keys)
# Phoebus must be started with holdkeys.jar on its class path.
try:
    from holdkeys import HoldKeys
    HoldKeys.install(widget, pvs)
except ImportError:
    from org.csstudio.display.builder.runtime.script import ScriptUtil
    ScriptUtil.getLogger().warning("Hold keys: holdkeys.jar is not on the Phoebus class path; keys are off")
