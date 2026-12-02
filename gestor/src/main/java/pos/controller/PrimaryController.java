package pos.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import pos.App;
import pos.repository.CategoryRepository;
import pos.service.CategoryService;

import java.io.IOException;

public class PrimaryController implements pos.ui.WorkspaceScreen {
    @FXML private javafx.scene.control.Button notificationButton;
    @FXML private Label salesTodayLabel;
    @FXML private Label revenueTodayLabel;
    @FXML private Label activeProductsLabel;
    @FXML private Label refundsTodayLabel;

    @Override public void onShown() { initialize(); }

    @FXML private void showNotifications() {
        var status = new javafx.scene.control.MenuItem("Base de datos: " + databaseStatus.getText());
        status.setDisable(true);
        var history = new javafx.scene.control.MenuItem("Abrir historial de ventas");
        history.setOnAction(event -> { try { openHistory(); } catch (IOException exception) {
            databaseStatus.setText("No se pudo abrir el historial");
        }});
        new javafx.scene.control.ContextMenu(status, history).show(notificationButton, javafx.geometry.Side.BOTTOM, 0, 8);
    }


    @FXML
    private Label databaseStatus;

    @FXML
    private Label categoryStatus;

    @FXML
    public void initialize() {
        CategoryService categoryService = new CategoryService(new CategoryRepository());
        try {
            int categoryCount = categoryService.findActiveCategories().size();
            categoryStatus.setText(categoryCount + " categorías");
            databaseStatus.setText("Conectada");
            var summary = new pos.service.DashboardService(new pos.repository.DashboardRepository()).loadToday();
            salesTodayLabel.setText(Long.toString(summary.salesToday()));
            revenueTodayLabel.setText(java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("es-PY")).format(summary.revenueToday()));
            activeProductsLabel.setText(Long.toString(summary.activeProducts()));
            refundsTodayLabel.setText(Long.toString(summary.refundsToday()));
        } catch (pos.repository.RepositoryException exception) {
            databaseStatus.setText("No se pudo cargar el resumen"); categoryStatus.setText("Catálogo no disponible");
            salesTodayLabel.setText("--"); revenueTodayLabel.setText("--");
            activeProductsLabel.setText("--"); refundsTodayLabel.setText("--");
        }
    }

    @FXML
    private void openCategories() throws IOException {
        App.setRoot("categories");
    }

    @FXML
    private void openProducts() throws IOException {
        App.setRoot("products");
    }

    @FXML
    private void openNewSale() throws IOException {
        App.setRoot("new-sale");
    }

    @FXML
    private void openHistory() throws IOException {
        App.setRoot("history");
    }
    @FXML private void openBackups() throws IOException {App.showBackups();}

}
