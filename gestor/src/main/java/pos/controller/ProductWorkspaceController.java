package pos.controller;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import pos.App;

/** Hosts catalogue tasks inside the application's existing window. */
public class ProductWorkspaceController {
    @FXML private StackPane taskContent;
    @FXML private Button backButton;
    @FXML private Label taskTitle, taskStatus, backHint;

    public void configure(String title, Parent content) {
        taskTitle.setText(title); taskContent.getChildren().setAll(content);
        taskStatus.setText(""); taskStatus.setVisible(false); taskStatus.setManaged(false); setBusy(false);
    }
    public void setBusy(boolean busy) {
        backButton.setDisable(busy);
        backHint.setVisible(!busy);
        backHint.setManaged(!busy);
    }
    @FXML private void back() {
        try { App.setRoot("products"); }
        catch (IOException exception) {
            taskStatus.setText("No se pudo volver al catálogo."); taskStatus.setVisible(true); taskStatus.setManaged(true);
        }
    }
}
