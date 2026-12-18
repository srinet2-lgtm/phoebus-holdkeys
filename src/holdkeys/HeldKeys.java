package holdkeys;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which keys are held down, and which PVs that keeps active.
 *
 * The operating system auto-repeats only the last key pressed, so this class
 * does not rely on key repeat: it remembers every held key itself. Two keys
 * may drive the same PV ("," and "&lt;"); the PV is released only when the
 * last of them is released. Generic in the key and PV types so that it can
 * be tested without JavaFX or Phoebus.
 *
 * @param <K> key type (JavaFX KeyCode at run time)
 * @param <P> PV type (Phoebus RuntimePV at run time)
 */
public final class HeldKeys<K, P> {
    private final Map<K, P> bindings;
    private final Map<K, P> held = new LinkedHashMap<>();

    public HeldKeys(Map<K, P> bindings) {
        this.bindings = bindings;
    }

    /** @return true if this key drives a PV */
    public boolean isBound(K key) {
        return bindings.containsKey(key);
    }

    /**
     * Key went down.
     * @return the PV to set to 1, or null (not a bound key, or an auto-repeat of a held key)
     */
    public P press(K key) {
        final P pv = bindings.get(key);
        if (pv == null || held.containsKey(key))
            return null;
        held.put(key, pv);
        return pv;
    }

    /**
     * Key went up.
     * @return the PV to set to 0, or null (not held, or another held key still drives it)
     */
    public P release(K key) {
        final P pv = held.remove(key);
        if (pv == null || held.containsValue(pv))
            return null;
        return pv;
    }

    /** @return each PV that a held key keeps active, once */
    public Set<P> active() {
        return new LinkedHashSet<>(held.values());
    }

    /** Forget every held key. @return the PVs to set to 0 */
    public Collection<P> releaseAll() {
        final Set<P> pvs = active();
        held.clear();
        return pvs;
    }
}
