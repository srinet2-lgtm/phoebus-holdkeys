package holdkeys;

import java.util.logging.Logger;

/**
 * Settings of one hold-key set: the key map, the values written on press and
 * release, the refresh period and a name. No JavaFX or Phoebus types here.
 */
public final class Settings {
    private static final Logger LOG = Logger.getLogger("holdkeys");
    public static final String DEFAULT_ID = "hold_keys";

    public final String keys;      // key map, see KeyMap
    public final Object on, off;   // values written on press / release
    public final int refreshMs;    // re-write "on" this often while held, 0 = never
    public final String id;        // name of the key set

    public Settings(String keys, Object on, Object off, int refreshMs, String id) {
        this.keys = keys;
        this.on = on;
        this.off = off;
        this.refreshMs = Math.max(0, refreshMs);
        this.id = (id == null || id.isBlank()) ? DEFAULT_ID : id.trim();
    }

    /** From macro texts (any may be null): HOLD_KEYS, HOLD_ON, HOLD_OFF, HOLD_MS, HOLD_ID. */
    public static Settings fromMacros(String keys, String on, String off, String ms, String id) {
        return new Settings(keys, value(on, 1), value(off, 0), number(ms, 200), id);
    }

    /** Text as an Integer or Double if it is one, else as text; missing gives the default. */
    static Object value(String text, Object dflt) {
        if (text == null || text.isBlank())
            return dflt;
        final String t = text.trim();
        try {
            return Integer.valueOf(t);
        } catch (NumberFormatException ex) {
            // not an integer
        }
        try {
            return Double.valueOf(t);
        } catch (NumberFormatException ex) {
            return t;
        }
    }

    static int number(String text, int dflt) {
        if (text == null || text.isBlank())
            return dflt;
        try {
            return Math.max(0, Integer.parseInt(text.trim()));
        } catch (NumberFormatException ex) {
            LOG.warning("Hold keys: '" + text + "' is not a number of ms, using " + dflt);
            return dflt;
        }
    }

    @Override
    public String toString() {
        return id + " [" + keys + "] on=" + on + " off=" + off + (refreshMs > 0 ? " every " + refreshMs + " ms" : " no refresh");
    }
}
