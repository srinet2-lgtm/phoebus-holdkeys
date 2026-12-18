package holdkeys;

import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;

/**
 * Tests of TextFocus. Opens no window, but JavaFX needs a display to start, so it is
 * skipped on a Linux machine without one. Run by build.sh; exit code 1 on failure.
 */
public final class TextFocusTest {
    private static int failures = 0;

    private static void check(boolean expected, Node focusOwner, String what) {
        if (TextFocus.isTyping(focusOwner) != expected) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }

    public static void main(String[] args) {
        if (System.getProperty("os.name").startsWith("Linux")
            && System.getenv("DISPLAY") == null) {
            System.out.println("holdkeys TextFocusTest: skipped, no display");
            return;
        }
        Platform.startup(() -> { });
        check(false, null, "no focus owner");
        check(false, new Button(), "button");
        check(true, new TextField(), "text field");
        final ComboBox<String> combo = new ComboBox<>();
        check(false, combo, "fixed drop-down list");
        combo.setEditable(true);
        check(true, combo, "editable drop-down list");
        check(true, combo.getEditor(), "text field of the drop-down list");
        final Spinner<Integer> spinner = new Spinner<>(0, 10, 1);
        check(false, spinner, "spinner without typing");
        spinner.setEditable(true);
        check(true, spinner, "editable spinner");
        final Button inside = new Button();
        new Group(inside);
        check(false, inside, "button inside a group");

        System.out.println(failures == 0 ? "holdkeys TextFocusTest: all checks passed" : "holdkeys TextFocusTest: " + failures + " failed");
        System.exit(failures == 0 ? 0 : 1);
    }
}
