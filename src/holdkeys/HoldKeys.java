package holdkeys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.csstudio.display.builder.model.DisplayModel;
import org.csstudio.display.builder.model.Widget;
import org.csstudio.display.builder.runtime.pv.RuntimePV;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;

/**
 * Hold a key to keep a PV "on", release it to set it "off", for any Phoebus display.
 *
 * Phoebus has no widget for this: its buttons react to the mouse, and display
 * scripts cannot see key presses. This class adds it. A display script (see
 * scripts/hold_keys.py) calls {@link #install(Widget, RuntimePV[])} with
 * the script's PVs, and the settings come from display macros:
 * <table>
 * <tr><td>HOLD_KEYS</td><td>key map, see {@link KeyMap}, e.g. "UP=1; DOWN=2"</td></tr>
 * <tr><td>HOLD_ON</td><td>value written when the key goes down (default 1)</td></tr>
 * <tr><td>HOLD_OFF</td><td>value written when the key goes up (default 0)</td></tr>
 * <tr><td>HOLD_MS</td><td>re-write HOLD_ON every this many ms while held (default 200, 0 = never)</td></tr>
 * <tr><td>HOLD_ID</td><td>name of this key set, so one display can have several (default "hold_keys")</td></tr>
 * </table>
 * Behaviour:
 * <ul>
 * <li>Several keys can be held at once; each drives its own PV.</li>
 * <li>Two keys may drive the same PV; it goes off when the last of them is released.</li>
 * <li>The operating system's key repeat is ignored. Instead, while a key is held
 *     its PV is written HOLD_ON again every HOLD_MS. Give the PV's record a
 *     timeout (for a bo record: HIGH) a little longer than that, and the IOC
 *     stops by itself if the release never arrives: window closed, Phoebus
 *     stopped, network lost.</li>
 * <li>When the window loses focus every held key is released.</li>
 * <li>Keys are ignored while a text field has the focus, and when Ctrl, Alt or
 *     Cmd is down, so typing and shortcuts still work.</li>
 * </ul>
 * The handler is installed once per window and key set, on the JavaFX thread,
 * and removes itself when the display is closed.
 */
public final class HoldKeys implements EventHandler<KeyEvent> {
    private static final Logger LOG = Logger.getLogger("holdkeys");
    private final Settings settings;
    private final Scene scene;
    private final Parent parent;
    private final HeldKeys<KeyCode, RuntimePV> keys;
    private final Timeline timer;
    private final ChangeListener<Boolean> focusListener;

    private HoldKeys(Settings settings, Scene scene, Parent parent, Map<KeyCode, RuntimePV> bindings) {
        this.settings = settings;
        this.scene = scene;
        this.parent = parent;
        this.keys = new HeldKeys<>(bindings);
        if (settings.refreshMs > 0) {
            timer = new Timeline(new KeyFrame(Duration.millis(settings.refreshMs), e -> refresh()));
            timer.setCycleCount(Animation.INDEFINITE);
            timer.play();
        } else
            timer = null;
        focusListener = (obs, was, focused) -> {
            if (!focused)
                releaseAll();
        };
    }

    /** Entry point for a display script: settings from the HOLD_* macros. */
    public static void install(Widget widget, RuntimePV[] pvs) throws Exception {
        final var m = widget.getEffectiveMacros();
        install(widget, pvs, Settings.fromMacros(m.getValue("HOLD_KEYS"), m.getValue("HOLD_ON"), m.getValue("HOLD_OFF"),
                                              m.getValue("HOLD_MS"), m.getValue("HOLD_ID")));
    }

    /** Entry point with the settings given by the caller (a script or another class). */
    public static void install(Widget widget, RuntimePV[] pvs, Settings settings) throws Exception {
        final DisplayModel model = widget.getTopDisplayModel();
        final String flag = "holdkeys_installed_" + settings.id;
        if (model.getUserData(flag) != null)
            return;
        model.setUserData(flag, Boolean.TRUE);

        final List<String> names = new ArrayList<>();
        for (RuntimePV pv : pvs)
            names.add(pv.getName());
        final List<String> bad = new ArrayList<>();
        final Map<KeyCode, RuntimePV> bindings = new HashMap<>();
        for (KeyMap.Binding b : KeyMap.parse(settings.keys, names, bad)) {
            try {
                bindings.put(KeyCode.valueOf(b.key), pvs[b.pvIndex]);
            } catch (IllegalArgumentException ex) {
                bad.add("unknown key name '" + b.key + "' (use JavaFX KeyCode names)");
            }
        }
        bad.forEach(msg -> LOG.warning("Hold keys " + settings.id + ": " + msg));
        if (bindings.isEmpty()) {
            LOG.warning("Hold keys " + settings.id + ": no keys bound, nothing installed");
            return;
        }

        // Phoebus may run the script several times at start-up, on worker threads.
        // This part runs on the JavaFX thread only, so one handler per window and key set.
        Platform.runLater(() -> {
            final Parent parent = model.getUserData(DisplayModel.USER_DATA_TOOLKIT_PARENT);
            final Scene scene = parent != null ? parent.getScene() : null;
            if (scene == null) {
                LOG.warning("Hold keys " + settings.id + ": display not shown yet, not installed");
                model.setUserData(flag, null);
                return;
            }
            final String sceneKey = "holdkeys." + settings.id;
            final Object old = scene.getProperties().get(sceneKey);
            if (old instanceof HoldKeys) {
                if (!((HoldKeys) old).closed())
                    return;
                ((HoldKeys) old).close();
            }
            final HoldKeys handler = new HoldKeys(settings, scene, parent, bindings);
            scene.getProperties().put(sceneKey, handler);
            scene.addEventFilter(KeyEvent.ANY, handler);
            if (scene.getWindow() != null)
                scene.getWindow().focusedProperty().addListener(handler.focusListener);
            LOG.info("Hold keys installed: " + settings);
        });
    }

    @Override
    public void handle(KeyEvent event) {
        if (closed()) {
            close();
            return;
        }
        final KeyCode code = event.getCode();
        if (!keys.isBound(code))
            return;
        if (event.getEventType() == KeyEvent.KEY_PRESSED) {
            if (scene.getFocusOwner() instanceof TextInputControl
                || event.isControlDown() || event.isAltDown() || event.isMetaDown() || event.isShortcutDown())
                return;
            write(keys.press(code), settings.on);       // null for the OS auto-repeat
            event.consume();
        } else if (event.getEventType() == KeyEvent.KEY_RELEASED) {
            // Releases are always handled, so a key pressed before the focus moved still stops.
            final RuntimePV pv = keys.release(code);    // null while another key holds the same PV
            if (pv != null) {
                write(pv, settings.off);
                event.consume();
            }
        }
    }

    /** Timer: keep each held key's PV at "on" (feeds the IOC timeout). */
    private void refresh() {
        if (closed()) {
            close();
            return;
        }
        for (RuntimePV pv : keys.active())
            write(pv, settings.on);
    }

    private void releaseAll() {
        for (RuntimePV pv : keys.releaseAll())
            write(pv, settings.off);
    }

    /** The display was closed or replaced in this window. */
    private boolean closed() {
        return parent.getScene() != scene;
    }

    private void close() {
        releaseAll();
        if (timer != null)
            timer.stop();
        scene.removeEventFilter(KeyEvent.ANY, this);
        if (scene.getWindow() != null)
            scene.getWindow().focusedProperty().removeListener(focusListener);
        scene.getProperties().remove("holdkeys." + settings.id, this);
    }

    private static void write(RuntimePV pv, Object value) {
        if (pv == null)
            return;
        try {
            pv.write(value);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Hold keys: cannot write " + pv.getName(), ex);
        }
    }
}
