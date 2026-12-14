package pos.controller;

import java.math.BigDecimal;
import java.util.Objects;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pos.App;
import javafx.util.StringConverter;
import pos.model.*;
import pos.repository.*;
import pos.service.*;
import pos.ui.Confirmations;

public class ProductFormController implements pos.ui.WorkspaceScreen {
    private final ProductService products = Services.products();
    private final CategoryService categories = Services.categories();
    private Product original;
    private String baseline;
    private long savedId;
    private Control validationControl;
    @FXML private Label formTitle, priceLabel, feedbackLabel;
    @FXML private TextField nameField, priceField, stockField;
    @FXML private Label stockLabel;
    @FXML private javafx.scene.layout.VBox initialStockBox;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private ComboBox<SaleUnit> saleUnitComboBox;
    @FXML private Button saveButton;

    @FXML public void initialize() {
        stockField.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("[0-9]*") ? change : null));
        priceField.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("[0-9]*") ? change : null));
        categoryComboBox.setConverter(new StringConverter<>() {
            public String toString(Category value) { return value == null ? "" : value.name() + (value.active() ? "" : " (inactiva)"); }
            public Category fromString(String value) { throw new UnsupportedOperationException(); }
        });
        saleUnitComboBox.setItems(FXCollections.observableArrayList(SaleUnit.values()));
        saleUnitComboBox.setConverter(new StringConverter<>() {
            public String toString(SaleUnit value) { return value == null ? "" : value == SaleUnit.UNIT ? "Por unidad" : "Por peso"; }
            public SaleUnit fromString(String value) { throw new UnsupportedOperationException(); }
        });
        saleUnitComboBox.valueProperty().addListener((observable, previous, unit) ->
                priceLabel.setText(unit == SaleUnit.WEIGHT ? "Precio por kilogramo (₲) *" : "Precio unitario (₲) *"));
        saleUnitComboBox.valueProperty().addListener((o,old,unit) -> stockLabel.setText(unit==SaleUnit.WEIGHT?"Stock inicial (gramos, opcional)":"Stock inicial (unidades, opcional)"));
        saleUnitComboBox.setValue(SaleUnit.UNIT);
        stockField.textProperty().addListener((o,old,value) -> clearError(stockField));
        nameField.textProperty().addListener((observable, previous, value) -> clearError(nameField));
        priceField.textProperty().addListener((observable, previous, value) -> clearError(priceField));
        categoryComboBox.valueProperty().addListener((observable, previous, value) -> clearError(categoryComboBox));
        saleUnitComboBox.valueProperty().addListener((observable, previous, value) -> clearError(saleUnitComboBox));
    }

    public void configure(Product product) {
        original = product;
        initialStockBox.setVisible(product==null);initialStockBox.setManaged(product==null);
        saleUnitComboBox.setDisable(product!=null && product.stockAmount()!=null);
        categoryComboBox.setItems(FXCollections.observableArrayList(categories.findAllCategories().stream()
                .filter(category -> category.active() || product != null && category.id() == product.categoryId()).toList()));
        formTitle.setText(product == null ? "Nuevo producto" : "Editar producto");
        saveButton.setText(product == null ? "Crear producto" : "Guardar cambios");
        if (product != null) {
            nameField.setText(product.name()); saleUnitComboBox.setValue(product.saleUnit());
            categoryComboBox.getItems().stream().filter(category -> category.id() == product.categoryId()).findFirst()
                    .ifPresent(categoryComboBox::setValue);
            priceField.setText((product.saleUnit() == SaleUnit.UNIT ? product.unitPrice() : product.pricePerKg()).toPlainString());
        }
        baseline = value();

        if (categoryComboBox.getItems().isEmpty()) { feedbackLabel.setText("Primero crea una categoría activa en Categorías."); }
    }
    private void clearError(Control control) {
        control.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"), false); control.setAccessibleHelp(null);
        if(validationControl==null || validationControl==control) {feedbackLabel.setText("");validationControl=null;}
    }
    private void validateInput(Control control, Runnable validation) {
        try { validation.run(); }
        catch (ValidationException exception) {
            validationControl=control;
            control.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"), true);
            control.setAccessibleHelp(exception.getMessage()); control.requestFocus(); throw exception;
        }
    }
    private String value() { return Objects.toString(nameField.getText(), "") + "|" + priceField.getText() + "|" + categoryComboBox.getValue() + "|" + saleUnitComboBox.getValue() + "|" + stockField.getText(); }
    public boolean hasPendingWork() { return baseline != null && !baseline.equals(value()); }
    private boolean mayClose() { return savedId > 0 || !hasPendingWork() || Confirmations.discard(App.window(), "Los cambios del producto no se guardaron. Si continúas, se perderán."); }
    public long getSavedId() { return savedId; }
    @Override public boolean canLeave() { return mayClose(); }
    @Override public void onShown() { nameField.requestFocus(); }
    @FXML private void cancel() {
        try { App.setRoot("products"); }
        catch (java.io.IOException exception) { feedbackLabel.setText("No se pudo volver al catálogo."); }
    }
    private static boolean priceChanged(Product before, SaleUnit unit, BigDecimal price) {
        BigDecimal previous = before.saleUnit() == SaleUnit.UNIT ? before.unitPrice() : before.pricePerKg();
        return before.saleUnit() != unit || previous == null || previous.compareTo(price) != 0;
    }
    @FXML private void save() {
        if (savedId > 0) { return; }
        try {
            validateInput(nameField, () -> ProductRules.validateName(nameField.getText()));
            validateInput(categoryComboBox, () -> { if(categoryComboBox.getValue()==null) { throw new ValidationException("Selecciona una categoría activa."); } });
            validateInput(saleUnitComboBox, () -> { if(saleUnitComboBox.getValue()==null) { throw new ValidationException("Selecciona la modalidad de venta."); } });
            validateInput(priceField, () -> ProductRules.receiptPrice(priceField.getText()));
            if(original==null) validateInput(stockField, () -> StockService.initialAmount(stockField.getText()));
            BigDecimal price = ProductRules.receiptPrice(priceField.getText());
            SaleUnit unit = saleUnitComboBox.getValue();
            var product = new Product(original == null ? 0 : original.id(), categoryComboBox.getValue().id(), nameField.getText(), unit,
                    unit == SaleUnit.UNIT ? price : null, unit == SaleUnit.WEIGHT ? price : null, original == null || original.active(), original == null ? StockService.initialAmount(stockField.getText()) : original.stockAmount());
            validationControl=null;
            if (original != null && priceChanged(original, unit, price)
                    && !pos.ui.ManagerAuthorization.authorize(App.window(), "Autoriza el cambio de precio")) { return; }
            if (original == null) { savedId = products.createProduct(product).id(); }
            else { products.updateProduct(product); savedId = product.id(); }
            saveButton.setDisable(true);
            App.finishProductTask(savedId, original == null ? "Producto creado. Los filtros se conservaron." : "Cambios guardados.");
        } catch (ValidationException | RepositoryException exception) { feedbackLabel.setText(exception.getMessage()); }
    }
}
