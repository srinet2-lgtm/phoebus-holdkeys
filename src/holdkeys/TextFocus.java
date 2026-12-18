package holdkeys;

import javafx.scene.Node;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;

/**
 * Is the operator typing? True when the focus is in a text field, or in an
 * editable drop-down list, date picker or spinner. JavaFX gives the focus of
 * those to the whole control, not to the text field inside it, so checking for
 * a text field alone is not enough.
 */
final class TextFocus {
    private TextFocus() {
    }

    /** @param focusOwner the scene's focus owner, may be null */
    static boolean isTyping(Node focusOwner) {
        for (Node n = focusOwner; n != null; n = n.getParent())
            if (n instanceof TextInputControl
                || n instanceof ComboBoxBase && ((ComboBoxBase<?>) n).isEditable()
                || n instanceof Spinner && ((Spinner<?>) n).isEditable())
                return true;
        return false;
    }
}
