package holdkeys;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Tests of KeyMap, Settings and HeldKeys, without JavaFX. Run by build.sh; exit code 1 on failure. */
public final class SelfTest {
    private static int failures = 0;

    private static void check(boolean ok, String what) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }

    public static void main(String[] args) {
        final List<String> pvs = Arrays.asList("loc://trigger(1)", "ca://MOTOR:JogF", "pva://MOTOR:JogR", "DEV:Fire");
        List<String> bad = new ArrayList<>();

        List<KeyMap.Binding> b = KeyMap.parse("UP=1; DOWN=2", pvs, bad);
        check(b.toString().equals("[UP->1, DOWN->2]") && bad.isEmpty(), "by index " + b);

        b = KeyMap.parse("w=MOTOR:JogF;s=ca://MOTOR:JogR\nF5 SPACE = DEV:Fire", pvs, bad);
        check(b.toString().equals("[W->1, S->2, F5->3, SPACE->3]") && bad.isEmpty(), "by name, prefixes, new lines, two keys " + b);

        b = KeyMap.parse("A=9; B=NO:SUCH; C; =1; D=", pvs, bad);
        check(b.isEmpty() && bad.size() == 5, "bad entries reported " + bad);

        check(KeyMap.parse(null, pvs, bad).isEmpty() && KeyMap.parse("  ", pvs, bad).isEmpty(), "empty map");

        check(Integer.valueOf(1).equals(Settings.value(null, 1)), "default on value");
        check(Integer.valueOf(5).equals(Settings.value(" 5 ", 1)), "integer value");
        check(Double.valueOf(2.5).equals(Settings.value("2.5", 1)), "double value");
        check("Jog".equals(Settings.value("Jog", 1)), "text value (e.g. a bo state name)");
        check(Settings.number("x", 200) == 200 && Settings.number("0", 200) == 0 && Settings.number(null, 7) == 7, "refresh ms");

        final Settings s = new Settings("UP=1", 1, 0, 200, " ");
        check(s.id.equals("hold_keys"), "default id");

        final HeldKeys<String, String> h = new HeldKeys<>(Map.of("UP", "pvUp", "COMMA", "pvDown", "LESS", "pvDown"));
        check(h.press("A") == null && !h.isBound("A"), "unbound key ignored");
        check("pvUp".equals(h.press("UP")) && h.press("UP") == null, "first press, then auto-repeat ignored");
        check("pvDown".equals(h.press("COMMA")) && h.active().size() == 2, "two keys held at once");
        h.press("LESS");
        check(h.release("COMMA") == null && "pvDown".equals(h.release("LESS")), "PV released with its last key");
        check(h.releaseAll().size() == 1 && h.active().isEmpty() && h.release("UP") == null, "release all");

        System.out.println(failures == 0 ? "holdkeys SelfTest: all checks passed" : "holdkeys SelfTest: " + failures + " failed");
        System.exit(failures == 0 ? 0 : 1);
    }
}
