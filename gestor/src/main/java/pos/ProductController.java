package pos;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.beans.property.ReadOnlyStringWrapper;
import pos.model.Category;
import pos.model.Product;
import pos.model.SaleUnit;
import pos.repository.CategoryRepository;
import pos.repository.ProductRepository;
import pos.repository.RepositoryException;
import pos.service.CategoryService;
import pos.service.ProductService;
import pos.service.ValidationException;

public class ProductController {
    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getIntegerInstance(new Locale("es", "PY"));

    private final ProductRepository productRepository = new ProductRepository();
    private final CategoryService categoryService =
            new CategoryService(new CategoryRepository());
    private final ProductService productService =
            new ProductService(productRepository, new CategoryRepository());

    private FilteredList<Product> filteredProducts;
    private List<Category> categories = List.of();
    private Product selectedProduct;

    @FXML
    private TableView<Product> productTable;
    @FXML
    private TableColumn<Product, String> nameColumn;
    @FXML
    private TableColumn<Product, String> categoryColumn;
    @FXML
    private TableColumn<Product, String> unitColumn;
    @FXML
    private TableColumn<Product, String> priceColumn;
    @FXML
    private TableColumn<Product, String> statusColumn;
    @FXML
    private TextField searchField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField priceField;
    @FXML
    private ComboBox<Category> categoryComboBox;
    @FXML
    private ComboBox<SaleUnit> saleUnitComboBox;
    @FXML
    private CheckBox includeInactiveCheckBox;
    @FXML
    private Label productCountLabel;
    @FXML
    private Label formTitle;
    @FXML
    private Label priceLabel;
    @FXML
    private Label feedbackLabel;
    @FXML
    private Button saveButton;
    @FXML
    private Button toggleStatusButton;

    @FXML
    public void initialize() {
        configureTable();
        configureSelectors();
        priceField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));

        searchField.textProperty().addListener(
                (observable, previous, query) -> applySearch(query));
        includeInactiveCheckBox.selectedProperty().addListener(
                (observable, previous, includeInactive) -> loadProducts(0));
        productTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, product) -> selectProduct(product));
        saleUnitComboBox.valueProperty().addListener(
                (observable, previous, unit) -> updatePriceLabel(unit));

        categories = categoryService.findAllCategories();
        categoryComboBox.setItems(FXCollections.observableArrayList(categories));
        loadProducts(0);
    }

    @FXML
    private void saveProduct() {
        try {
            if (categoryComboBox.getValue() == null) {
                throw new ValidationException("Selecciona una categoría");
            }
            if (saleUnitComboBox.getValue() == null) {
                throw new ValidationException("Selecciona la modalidad de venta");
            }

            BigDecimal price;
            try {
                price = new BigDecimal(priceField.getText().trim());
            } catch (NumberFormatException exception) {
                throw new ValidationException("Ingresa un precio válido en guaraníes");
            }

            SaleUnit unit = saleUnitComboBox.getValue();
            Product product = new Product(
                    selectedProduct == null ? 0 : selectedProduct.id(),
                    categoryComboBox.getValue().id(),
                    nameField.getText(),
                    unit,
                    unit == SaleUnit.UNIT ? price : null,
                    unit == SaleUnit.WEIGHT ? price : null,
                    selectedProduct == null || selectedProduct.active());

            if (selectedProduct == null) {
                Product created = productService.createProduct(product);
                clearForm();
                loadProducts(created.id());
                showFeedback("Producto creado correctamente.", false);
            } else {
                long id = selectedProduct.id();
                productService.updateProduct(product);
                loadProducts(id);
                showFeedback("Cambios guardados.", false);
            }
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void toggleProductStatus() {
        if (selectedProduct == null) {
            return;
        }

        boolean activate = !selectedProduct.active();
        String verb = activate ? "reactivar" : "desactivar";
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "¿Deseas " + verb + " “" + selectedProduct.name() + "”?",
                ButtonType.CANCEL,
                ButtonType.OK);
        confirmation.setTitle("Confirmar acción");
        confirmation.setHeaderText(null);

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            long id = selectedProduct.id();
            productService.setProductActive(id, activate);
            loadProducts(id);
            showFeedback(
                    activate ? "Producto reactivado." : "Producto desactivado.",
                    false);
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void clearForm() {
        selectedProduct = null;
        productTable.getSelectionModel().clearSelection();
        nameField.clear();
        priceField.clear();
        if (categoryComboBox.getItems().isEmpty()) {
            categoryComboBox.setValue(null);
        } else {
            categoryComboBox.getSelectionModel().clearSelection();
        }
        saleUnitComboBox.getSelectionModel().select(SaleUnit.UNIT);
        formTitle.setText("Nuevo producto");
        saveButton.setText("Crear producto");
        toggleStatusButton.setDisable(true);
        toggleStatusButton.setText("Desactivar");
        showFeedback("", false);
    }

    @FXML
    private void openDashboard() throws IOException {
        App.setRoot("primary");
    }

    @FXML
    private void openCategories() throws IOException {
        App.setRoot("categories");
    }

    @FXML
    private void openNewSale() throws IOException {
        App.setRoot("new-sale");
    }

    @FXML
    private void openHistory() throws IOException {
        App.setRoot("history");
    }

    private void configureTable() {
        nameColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        categoryColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(categoryName(cell.getValue().categoryId())));
        unitColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().saleUnit() == SaleUnit.UNIT ? "Por unidad" : "Por peso"));
        priceColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatPrice(cell.getValue())));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().active() ? "Activo" : "Inactivo"));
    }

    private void configureSelectors() {
        categoryComboBox.setCellFactory(list -> new CategoryCell());
        categoryComboBox.setButtonCell(new CategoryCell());
        saleUnitComboBox.setItems(FXCollections.observableArrayList(SaleUnit.values()));
        saleUnitComboBox.setCellFactory(list -> new SaleUnitCell());
        saleUnitComboBox.setButtonCell(new SaleUnitCell());
        saleUnitComboBox.getSelectionModel().select(SaleUnit.UNIT);
    }

    private void loadProducts(long selectId) {
        List<Product> products = productService.findProducts(
                searchField.getText(),
                includeInactiveCheckBox.isSelected());
        filteredProducts = new FilteredList<>(FXCollections.observableArrayList(products));
        productTable.setItems(filteredProducts);
        applySearch(searchField.getText());
        if (selectId > 0) {
            filteredProducts.stream()
                    .filter(product -> product.id() == selectId)
                    .findFirst()
                    .ifPresent(product -> productTable.getSelectionModel().select(product));
        }
    }

    private void applySearch(String query) {
        if (filteredProducts == null) {
            return;
        }
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredProducts.setPredicate(product ->
                product.name().toLowerCase(Locale.ROOT).contains(normalized));
        productCountLabel.setText(filteredProducts.size() + " productos");
    }

    private void selectProduct(Product product) {
        Product previousProduct = selectedProduct;
        selectedProduct = product;
        boolean hasSelection = product != null;
        toggleStatusButton.setDisable(!hasSelection);
        if (!hasSelection) {
            if (previousProduct != null) {
                resetEditor();
            }
            return;
        }

        nameField.setText(product.name());
        categoryComboBox.getSelectionModel().select(
                categories.stream()
                        .filter(category -> category.id() == product.categoryId())
                        .findFirst()
                        .orElse(null));
        saleUnitComboBox.getSelectionModel().select(product.saleUnit());
        BigDecimal price = product.saleUnit() == SaleUnit.UNIT
                ? product.unitPrice()
                : product.pricePerKg();
        priceField.setText(price == null ? "" : price.toPlainString());
        formTitle.setText("Editar producto");
        saveButton.setText("Guardar cambios");
        toggleStatusButton.setText(product.active() ? "Desactivar" : "Reactivar");
        showFeedback(product.active() ? "Producto activo" : "Producto inactivo", false);
    }

    private String categoryName(long categoryId) {
        return categories.stream()
                .filter(category -> category.id() == categoryId)
                .map(Category::name)
                .findFirst()
                .orElse("Categoría no disponible");
    }

    private String formatPrice(Product product) {
        BigDecimal value = product.saleUnit() == SaleUnit.UNIT
                ? product.unitPrice()
                : product.pricePerKg();
        if (value == null) {
            return "—";
        }
        String suffix = product.saleUnit() == SaleUnit.UNIT ? " / unidad" : " / kg";
        return CURRENCY_FORMAT.format(value.longValue()) + " ₲" + suffix;
    }

    private void updatePriceLabel(SaleUnit unit) {
        if (unit == SaleUnit.WEIGHT) {
            priceLabel.setText("Precio por kilogramo (₲) *");
            priceField.setPromptText("Ej. 25000");
        } else {
            priceLabel.setText("Precio unitario (₲) *");
            priceField.setPromptText("Ej. 5000");
        }
    }

    private void showFeedback(String message, boolean error) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
        if (message != null && !message.isBlank()) {
            feedbackLabel.getStyleClass().add(error ? "feedback-error" : "feedback-success");
        }
    }

    private void resetEditor() {
        nameField.clear();
        priceField.clear();
        categoryComboBox.getSelectionModel().clearSelection();
        saleUnitComboBox.getSelectionModel().select(SaleUnit.UNIT);
        formTitle.setText("Nuevo producto");
        saveButton.setText("Crear producto");
        toggleStatusButton.setText("Desactivar");
        showFeedback("", false);
    }

    private static final class CategoryCell extends ListCell<Category> {
        @Override
        protected void updateItem(Category category, boolean empty) {
            super.updateItem(category, empty);
            if (empty || category == null) {
                setText(null);
            } else {
                setText(category.name() + (category.active() ? "" : " (inactiva)"));
            }
        }
    }

    private static final class SaleUnitCell extends ListCell<SaleUnit> {
        @Override
        protected void updateItem(SaleUnit unit, boolean empty) {
            super.updateItem(unit, empty);
            if (empty || unit == null) {
                setText(null);
            } else {
                setText(unit == SaleUnit.UNIT ? "Por unidad" : "Por peso");
            }
        }
    }
}
