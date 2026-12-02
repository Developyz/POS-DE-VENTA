package pos.ui;

import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.*;

public final class ScreenShortcuts {
    private ScreenShortcuts() { }
    public static void install(Scene scene) {
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), () -> {
            for (String id : new String[]{"searchField", "productSearchField", "ticketSearchField"}) {
                var node = scene.getRoot().lookup("#" + id);
                if (node instanceof TextInputControl field && !field.isDisabled() && field.isVisible()) {
                    field.requestFocus(); field.selectAll(); return;
                }
            }
        });
    }
}
