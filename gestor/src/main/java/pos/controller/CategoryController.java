package pos.controller;

import java.io.IOException;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import org.kordamp.ikonli.javafx.FontIcon;
import pos.App;
import pos.model.Category;
import pos.model.CategoryIcon;
import pos.repository.CategoryRepository;
import pos.repository.RepositoryException;
import pos.service.CategoryService;
import pos.service.ValidationException;

public class CategoryController implements pos.ui.WorkspaceScreen {
    private String editorBaseline;
    private boolean restoringSelection;

    private String editorValue() {
        return nameField.getText() + "|" + iconComboBox.getValue() + "|" + colorPicker.getValue();
    }
    @Override public boolean hasPendingWork() { return editorBaseline != null && !editorBaseline.equals(editorValue()); }
    @Override public void onShown() {
        if (!hasPendingWork()) { loadCategories(selectedCategory == null ? 0 : selectedCategory.id()); }
    }
    private boolean discardEditor() {
        return !hasPendingWork() || pos.ui.Confirmations.discard(categoryList.getScene().getWindow(),
                "Los cambios de la categoría no se guardaron. Si continúas, se perderán.");
    }

    private static final String DEFAULT_COLOR = "#32A9D2";

    private final CategoryService categoryService =
            new CategoryService(new CategoryRepository());
    private FilteredList<Category> filteredCategories;

    @FXML
    private ListView<Category> categoryList;
    @FXML
    private TextField searchField;
    @FXML
    private TextField nameField;
    @FXML
    private ComboBox<CategoryIcon> iconComboBox;
    @FXML
    private javafx.scene.control.ColorPicker colorPicker;
    @FXML
    private StackPane iconPreview;
    @FXML
    private FontIcon previewIcon;
    @FXML
    private Label countLabel;
    @FXML
    private Label feedbackLabel;
    @FXML
    private Label formTitle;
    @FXML
    private Button saveButton;
    @FXML
    private Button toggleStatusButton;
    @FXML
    private Button deleteButton;

    private Category selectedCategory;

    @FXML
    public void initialize() {
        iconComboBox.setItems(FXCollections.observableArrayList(CategoryIcon.options()));
        iconComboBox.setCellFactory(list -> new IconOptionCell());
        iconComboBox.setButtonCell(new IconOptionCell());
        iconComboBox.getSelectionModel().select(CategoryIcon.TAG);
        colorPicker.setValue(Color.web(DEFAULT_COLOR));

        categoryList.setCellFactory(list -> new CategoryCell());
        categoryList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> selectCategory(selected));
        searchField.textProperty().addListener(
                (observable, previous, query) -> applySearch(query));
        iconComboBox.valueProperty().addListener(
                (observable, previous, selected) -> refreshPreview());
        colorPicker.valueProperty().addListener(
                (observable, previous, selected) -> refreshPreview());

        loadCategories(0);
        editorBaseline = editorValue();
    }

    @FXML
    private void saveCategory() {
        try {
            CategoryIcon icon = iconComboBox.getValue();
            String colorHex = toHex(colorPicker.getValue());

            if (selectedCategory == null) {
                Category created = categoryService.createCategory(
                        nameField.getText(),
                        icon == null ? null : icon.key(),
                        colorHex);
                resetForm();
                loadCategories(created.id());
                showFeedback("Categoría creada correctamente.", false);
            } else {
                long id = selectedCategory.id();
                categoryService.updateCategory(
                        id,
                        nameField.getText(),
                        icon == null ? null : icon.key(),
                        colorHex);
                editorBaseline = editorValue();
                loadCategories(id);
                showFeedback("Cambios guardados.", false);
            }
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void toggleCategoryStatus() {
        if(categoryList.getSelectionModel().getSelectedItem()==null
                || !categoryList.getItems().contains(categoryList.getSelectionModel().getSelectedItem())) return;
        if (!discardEditor()) { return; }
        if (selectedCategory == null) {
            return;
        }

        boolean activate = !selectedCategory.active();
        String action = activate ? "activar" : "desactivar";
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "¿Deseas " + action + " la categoría “"
                        + selectedCategory.name() + "”?",
                ButtonType.CANCEL,
                ButtonType.OK);
        confirmation.setHeaderText(null);
        confirmation.setTitle("Confirmar acción");

        if(!activate) confirmation.getDialogPane().getStyleClass().add("app-dialog-destructive");
        ((Button)confirmation.getDialogPane().lookupButton(ButtonType.OK)).setText(activate?"Activar categoría":"Desactivar categoría");
        pos.ui.AppDialogs.style(confirmation);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            long id = selectedCategory.id();
            categoryService.setCategoryActive(id, activate);
            editorBaseline = editorValue();
            loadCategories(id);
            showFeedback(
                    activate ? "Categoría activada." : "Categoría desactivada.",
                    false);
        } catch (RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void deleteCategory() {
        if(categoryList.getSelectionModel().getSelectedItem()==null
                || !categoryList.getItems().contains(categoryList.getSelectionModel().getSelectedItem())) return;
        if (!discardEditor()) { return; }
        if (selectedCategory == null) {
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "La eliminación es permanente y solo es posible si no hay productos asociados.\n\n"
                        + "¿Eliminar “" + selectedCategory.name() + "”?",
                ButtonType.CANCEL,
                ButtonType.OK);
        confirmation.setHeaderText(null);
        confirmation.setTitle("Eliminar categoría");

        confirmation.getDialogPane().getStyleClass().add("app-dialog-destructive");
        ((Button)confirmation.getDialogPane().lookupButton(ButtonType.OK)).setText("Eliminar categoría");
        pos.ui.AppDialogs.style(confirmation);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            categoryService.deleteCategory(selectedCategory.id());
            resetForm();
            loadCategories(0);
            showFeedback("Categoría eliminada.", false);
        } catch (RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void clearForm() {
        if (discardEditor()) { resetForm(); }
    }

    private void resetForm() {
        selectedCategory = null;
        restoringSelection = true;
        categoryList.getSelectionModel().clearSelection();
        restoringSelection = false;
        nameField.clear();
        iconComboBox.getSelectionModel().select(CategoryIcon.TAG);
        colorPicker.setValue(Color.web(DEFAULT_COLOR));
        formTitle.setText("Nueva categoría");
        saveButton.setText("Crear categoría");
        toggleStatusButton.setDisable(true);
        deleteButton.setDisable(true);
        toggleStatusButton.setText("Desactivar");
        showFeedback("", false);
        editorBaseline = editorValue();
    }

    @FXML
    private void openDashboard() throws IOException {
        App.setRoot("primary");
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

    private void loadCategories(long selectId) {
        filteredCategories = new FilteredList<>(
                FXCollections.observableArrayList(categoryService.findAllCategories()));
        categoryList.setItems(filteredCategories);
        applySearch(searchField.getText());
        countLabel.setText(filteredCategories.size() + " categorías");

        if (selectId > 0) {
            filteredCategories.stream()
                    .filter(category -> category.id() == selectId)
                    .findFirst()
                    .ifPresent(category -> categoryList.getSelectionModel().select(category));
        }
    }

    private void applySearch(String query) {
        if (filteredCategories == null) {
            return;
        }
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredCategories.setPredicate(category ->
                category.name().toLowerCase(Locale.ROOT).contains(normalized));
        countLabel.setText(filteredCategories.size() + " categorías");
    }

    private void selectCategory(Category category) {
        boolean visibleSelection=category!=null && categoryList.getItems().contains(category);
        toggleStatusButton.setDisable(!visibleSelection);deleteButton.setDisable(!visibleSelection);
        if (restoringSelection || category==null) { return; }
        if (!discardEditor()) {
            var previous = selectedCategory;
            javafx.application.Platform.runLater(() -> {
                restoringSelection = true;
                try { categoryList.getSelectionModel().select(previous); }
                finally { restoringSelection = false; }
            });
            return;
        }
        selectedCategory = category;
        boolean hasSelection = category != null;
        toggleStatusButton.setDisable(!hasSelection);
        deleteButton.setDisable(!hasSelection);
        if (!hasSelection) {
            return;
        }

        nameField.setText(category.name());
        iconComboBox.getSelectionModel().select(CategoryIcon.fromKey(category.iconKey()));
        colorPicker.setValue(Color.web(category.colorHex()));
        formTitle.setText("Editar categoría");
        saveButton.setText("Guardar cambios");
        toggleStatusButton.setText(category.active() ? "Desactivar" : "Activar");
        editorBaseline = editorValue();
        showFeedback(
                category.active() ? "Categoría activa" : "Categoría inactiva",
                false);
    }

    private void refreshPreview() {
        CategoryIcon icon = iconComboBox.getValue();
        if (icon != null) {
            previewIcon.setIconLiteral(icon.displayLiteral());
        }
        Color color = colorPicker.getValue();
        if (color != null) {
            previewIcon.setIconColor(Color.WHITE);
            iconPreview.setStyle("-fx-background-color: " + toHex(color) + ";");
        }
    }

    private void showFeedback(String message, boolean error) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
        if (message != null && !message.isBlank()) {
            feedbackLabel.getStyleClass().add(error ? "feedback-error" : "feedback-success");
        }
    }

    private String toHex(Color color) {
        return String.format(
                "#%02X%02X%02X",
                Math.round(color.getRed() * 255),
                Math.round(color.getGreen() * 255),
                Math.round(color.getBlue() * 255));
    }

    private final class IconOptionCell extends ListCell<CategoryIcon> {
        @Override
        protected void updateItem(CategoryIcon item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            setText(item.label());
            FontIcon icon = new FontIcon(item.displayLiteral());
            icon.setIconSize(14);
            setGraphic(icon);
        }
    }

    private static final class CategoryCell extends ListCell<Category> {
        @Override
        protected void updateItem(Category category, boolean empty) {
            super.updateItem(category, empty);
            if (empty || category == null) {
                setText(null);
                setGraphic(null);
                return;
            }

            FontIcon icon = new FontIcon(CategoryIcon.fromKey(category.iconKey()).displayLiteral());
            icon.setIconSize(17);
            icon.setIconColor(Color.WHITE);
            StackPane iconBadge = new StackPane(icon);
            iconBadge.setMinSize(38, 38);
            iconBadge.setMaxSize(38, 38);
            iconBadge.setStyle("-fx-background-color: " + category.colorHex()
                    + "; -fx-background-radius: 10;");

            Label name = new Label(category.name());
            name.getStyleClass().add("category-row-name");
            Label status = new Label(category.active() ? "Activa" : "Inactiva");
            status.getStyleClass().add(
                    category.active() ? "category-state-active" : "category-state-inactive");
            VBox text = new VBox(4, name, status);
            Region spacer = new Region();
            HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

            HBox row = new HBox(12, iconBadge, text, spacer);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 8, 6, 8));
            setGraphic(row);
            setText(null);
        }
    }
    @FXML private void openBackups() throws IOException {App.showBackups();}

}
