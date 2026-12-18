package holdkeys;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses a hold-key map: which keys drive which script PV.
 *
 * <pre>
 *   "Z=1; X=2; COMMA LESS=3; PERIOD GREATER=4"
 *      Z drives script PV 1, X drives PV 2, "," or "&lt;" drive PV 3 ...
 *   "UP=ca://MOTOR:JogF; DOWN=ca://MOTOR:JogR"
 *      a PV can also be named; it must be one of the script's PVs
 * </pre>
 *
 * Entries are separated by ";" (or a new line). Left of "=" is one or more
 * JavaFX KeyCode names (A, Z, UP, PAGE_UP, COMMA, DIGIT1, F5 ...), separated
 * by spaces. Right of "=" is a script PV: its index in the script's PV list
 * (0 is usually the trigger PV), or its name with or without the "ca://" or
 * "pva://" prefix. No JavaFX or Phoebus types here, so the class is tested on
 * its own.
 */
public final class KeyMap {

    /** One key name bound to one script PV index. */
    public static final class Binding {
        public final String key;     // JavaFX KeyCode name, upper case
        public final int pvIndex;    // index into the script's PV array

        public Binding(String key, int pvIndex) {
            this.key = key;
            this.pvIndex = pvIndex;
        }

        @Override
        public String toString() {
            return key + "->" + pvIndex;
        }
    }

    private KeyMap() {
    }

    /**
     * @param spec    the map text; null or blank gives an empty list
     * @param pvNames names of the script PVs, in order
     * @param bad     receives a message for every entry that is skipped
     */
    public static List<Binding> parse(String spec, List<String> pvNames, List<String> bad) {
        final List<Binding> out = new ArrayList<>();
        if (spec == null || spec.isBlank())
            return out;
        for (String entry : spec.split("[;\\n]")) {
            entry = entry.trim();
            if (entry.isEmpty())
                continue;
            final int eq = entry.lastIndexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) {
                bad.add("entry '" + entry + "' is not KEYS=PV");
                continue;
            }
            final int index = pvIndex(entry.substring(eq + 1).trim(), pvNames);
            if (index < 0) {
                bad.add("entry '" + entry + "': no such script PV");
                continue;
            }
            for (String name : entry.substring(0, eq).trim().split("\\s+"))
                if (!name.isEmpty())
                    out.add(new Binding(name.toUpperCase(), index));
        }
        return out;
    }

    /** @return the index of the script PV given by number or name, or -1 */
    static int pvIndex(String ref, List<String> pvNames) {
        try {
            final int i = Integer.parseInt(ref);
            return i >= 0 && i < pvNames.size() ? i : -1;
        } catch (NumberFormatException ex) {
            // not a number: look the name up
        }
        final String want = bare(ref);
        for (int i = 0; i < pvNames.size(); i++)
            if (bare(pvNames.get(i)).equals(want))
                return i;
        return -1;
    }

    /** PV name without a "ca://", "pva://" ... prefix */
    static String bare(String name) {
        final int sep = name.indexOf("://");
        return (sep >= 0 ? name.substring(sep + 3) : name).trim();
    }
}
