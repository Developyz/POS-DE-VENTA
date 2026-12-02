package pos.ui;

import javafx.scene.control.*;
import javafx.stage.Window;

public final class Confirmations {
    private Confirmations() { }

    public static boolean discard(Window owner, String message) {
        return confirm(owner, "Cambios sin guardar", message, "Descartar cambios", true);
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