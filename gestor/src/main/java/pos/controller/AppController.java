package pos.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import pos.database.DatabaseManager;
import pos.repository.CategoryRepository;
import pos.service.CategoryService;

public class AppController {
    @FXML
    private Label databaseStatus;

    @FXML
    private Label categoryStatus;

    @FXML
    public void initialize() {
        CategoryService categoryService = new CategoryService(new CategoryRepository());
        int categoryCount = categoryService.findActiveCategories().size();
        databaseStatus.setText(DatabaseManager.databasePath().toString());
        categoryStatus.setText(categoryCount + " categorías disponibles");
    }
}
