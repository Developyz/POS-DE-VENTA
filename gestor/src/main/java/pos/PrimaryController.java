package pos;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import pos.repository.CategoryRepository;
import pos.service.CategoryService;

import java.io.IOException;

public class PrimaryController {

    @FXML
    private Label databaseStatus;

    @FXML
    private Label categoryStatus;

    @FXML
    public void initialize() {
        CategoryService categoryService = new CategoryService(new CategoryRepository());
        int categoryCount = categoryService.findActiveCategories().size();
        databaseStatus.setText("Conectada");
        categoryStatus.setText(categoryCount + " categorías");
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
}
