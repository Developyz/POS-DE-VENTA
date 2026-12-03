package pos.ui;

import javafx.scene.control.*;
import javafx.stage.Window;

public final class Confirmations {
    private Confirmations() { }

    public static boolean discard(Window owner, String message) {
        var accept = new ButtonType("Descartar cambios", ButtonBar.ButtonData.OK_DONE);
        var cancel = new ButtonType("Seguir editando", ButtonBar.ButtonData.CANCEL_CLOSE);
        var alert = new Alert(Alert.AlertType.CONFIRMATION, message, cancel, accept);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle("Cambios sin guardar");
        alert.setHeaderText("¿Descartar los cambios?");
        var icon = new org.kordamp.ikonli.javafx.FontIcon("fas-exclamation-triangle");
        icon.setIconSize(22);
        icon.getStyleClass().add("app-dialog-notice-icon");
        var badge = new javafx.scene.layout.StackPane(icon);
        badge.getStyleClass().add("app-dialog-notice-badge");
        alert.setGraphic(badge);
        alert.getDialogPane().getStyleClass().add("app-dialog-destructive");
        AppDialogs.style(alert);
        ((Button) alert.getDialogPane().lookupButton(accept)).setDefaultButton(false);
        var keepEditing = (Button) alert.getDialogPane().lookupButton(cancel);
        keepEditing.setDefaultButton(true);
        alert.setOnShown(event -> keepEditing.requestFocus());
        return alert.showAndWait().orElse(cancel) == accept;
    }

    public static boolean confirm(Window owner, String title, String message, String action) {
        return confirm(owner,title,message,action,false);
    }

    public static boolean confirm(Window owner, String title, String message, String action, boolean destructive) {
        var accept = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
        var cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        var alert = new Alert(Alert.AlertType.CONFIRMATION, message, cancel, accept);
        if (owner != null) { alert.initOwner(owner); }
        alert.setTitle(title);
        alert.setHeaderText(null);
        if(destructive) alert.getDialogPane().getStyleClass().add("app-dialog-destructive");
        AppDialogs.style(alert);
        return alert.showAndWait().orElse(cancel) == accept;
    }
}