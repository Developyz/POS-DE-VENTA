package pos.ui;

import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import pos.repository.RepositoryException;
import pos.service.ManagerPinService;
import pos.service.ValidationException;

/** Asks for the manager PIN before a protected action, only when a PIN is configured. */
public final class ManagerAuthorization {
    private static final ManagerPinService service = pos.service.Services.managerPin();

    private ManagerAuthorization() {
    }

    public static ManagerPinService service() {
        return service;
    }

    /** Returns true when the action may continue. */
    public static boolean authorize(Window owner, String action) {
        try {
            if (!service.isConfigured()) {
                return true;
            }
        } catch (RepositoryException exception) {
            return false;
        }
        var field = pinField();
        var error = new Label();
        error.getStyleClass().add("feedback-error");
        error.setWrapText(true);
        error.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        var label = new Label("PIN de encargado");
        label.getStyleClass().add("field-label");
        label.setLabelFor(field);
        var content = new VBox(8, label, field, error);

        var accept = new ButtonType("Autorizar", ButtonBar.ButtonData.OK_DONE);
        var cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        var alert = new Alert(Alert.AlertType.NONE, null, cancel, accept);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle("Autorización");
        alert.setHeaderText(action);
        alert.getDialogPane().setContent(content);
        AppDialogs.style(alert);
        var acceptButton = (Button) alert.getDialogPane().lookupButton(accept);
        acceptButton.setDefaultButton(true);
        acceptButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                service.verify(field.getText());
            } catch (ValidationException | RepositoryException exception) {
                error.setText(exception.getMessage());
                field.clear();
                field.requestFocus();
                event.consume();
            }
        });
        alert.setOnShown(event -> field.requestFocus());
        return alert.showAndWait().orElse(cancel) == accept;
    }

    public static PasswordField pinField() {
        var field = new PasswordField();
        field.setPrefColumnCount(8);
        field.setMaxWidth(200);
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("[0-9]{0,8}") ? change : null));
        return field;
    }
}
