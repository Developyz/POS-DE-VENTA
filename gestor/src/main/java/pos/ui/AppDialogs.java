package pos.ui;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

/** Shared presentation only: callers keep ownership, content, actions and keyboard behavior. */
public final class AppDialogs {
    private static final String STYLE=Objects.requireNonNull(
            AppDialogs.class.getResource("/pos/dialogs.css"),"Falta el estilo de los avisos").toExternalForm();
    private static final List<String> TYPE_CLASSES=List.of("app-dialog-confirmation","app-dialog-error",
            "app-dialog-warning","app-dialog-information","app-dialog-none");
    private AppDialogs() { }

    /**
     * Apply after configuring an Alert and before showing it. This method is idempotent and
     * deliberately does not change content, ButtonTypes, default/cancel states or event handlers.
     * INFORMATION stays informational; an explicitly successful notice may also add
     * app-dialog-success to its DialogPane without changing the AlertType.
     */
    public static void style(Alert alert) {
        Objects.requireNonNull(alert,"alert");
        DialogPane pane=alert.getDialogPane();
        if(!pane.getStylesheets().contains(STYLE)) pane.getStylesheets().add(STYLE);
        if(!pane.getStyleClass().contains("app-dialog")) pane.getStyleClass().add("app-dialog");
        pane.getStyleClass().removeAll(TYPE_CLASSES);
        pane.getStyleClass().add("app-dialog-"+alert.getAlertType().name().toLowerCase(Locale.ROOT));
        if(pane.getPrefWidth()==Region.USE_COMPUTED_SIZE) pane.setPrefWidth(540);
        pane.setMinWidth(Region.USE_PREF_SIZE);
        // DialogPane's text-only content can wrap without replacing a caller's custom content.
        if(pane.getContent()==null) for(var node:pane.lookupAll(".content.label")) if(node instanceof Label label) {
            label.setWrapText(true);label.setMinHeight(Region.USE_PREF_SIZE);
        }
        for(var type:pane.getButtonTypes()) if(pane.lookupButton(type) instanceof Button button) {
            if(!button.getStyleClass().contains("app-dialog-action")) button.getStyleClass().add("app-dialog-action");
            button.getStyleClass().removeAll("app-dialog-primary","app-dialog-secondary");
            var data=type.getButtonData();
            boolean primary=data==ButtonBar.ButtonData.OK_DONE || data==ButtonBar.ButtonData.YES
                    || data==ButtonBar.ButtonData.APPLY || data==ButtonBar.ButtonData.FINISH
                    || data==ButtonBar.ButtonData.NEXT_FORWARD;
            button.getStyleClass().add(primary?"app-dialog-primary":"app-dialog-secondary");
            button.setMinWidth(Region.USE_PREF_SIZE);
        }
    }
}