package pos.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pos.App;
import pos.model.*;
import pos.repository.*;
import pos.service.*;
import pos.ui.*;

public class ProductController implements WorkspaceScreen {
    private final ProductService products = new ProductService(new ProductRepository(), new CategoryRepository());
    private final CategoryService categoriesService = new CategoryService(new CategoryRepository());
    private FilteredList<Product> filteredProducts;
    private List<Category> categories = List.of();
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> nameColumn, categoryColumn, unitColumn, priceColumn, statusColumn, stockColumn;
    @FXML private TextField searchField;
    @FXML private CheckBox includeInactiveCheckBox;
    @FXML private Label productCountLabel, feedbackLabel, productPlaceholder;
    @FXML private MenuItem editProductItem, toggleStatusItem, stockItem;
    @FXML private ContextMenu productMenu;

    @FXML public void initialize() {
        productTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        categoryColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(categories.stream()
                .filter(category -> category.id() == cell.getValue().categoryId()).map(Category::name).findFirst().orElse("Categoría no disponible")));
        unitColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().saleUnit() == SaleUnit.UNIT ? "Por unidad" : "Por peso"));
        priceColumn.setCellValueFactory(cell -> {
            Product product = cell.getValue();
            BigDecimal price = product.saleUnit() == SaleUnit.UNIT ? product.unitPrice() : product.pricePerKg();
            return new ReadOnlyStringWrapper(NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-PY")).format(price)
                    + " ₲ / " + (product.saleUnit() == SaleUnit.UNIT ? "unidad" : "kg"));
        });
        stockColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(StockAmounts.format(cell.getValue().stockAmount(), cell.getValue().saleUnit())));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().active() ? "Activo" : "Inactivo"));
        for (var column : List.of(nameColumn, categoryColumn, unitColumn, priceColumn, stockColumn, statusColumn)) {
            column.setCellFactory(value -> new TableCell<>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty); setText(empty ? null : item);
                    setTooltip(empty || item == null ? null : new Tooltip(item));
                }
            });
        }
        TableReadability.wrap(nameColumn);
        TableReadability.wrap(categoryColumn);
        categoryColumn.setMinWidth(90);
        nameColumn.setMinWidth(160);
        editProductItem.disableProperty().bind(productTable.getSelectionModel().selectedItemProperty().isNull());
        toggleStatusItem.disableProperty().bind(editProductItem.disableProperty());
        stockItem.disableProperty().bind(editProductItem.disableProperty());
        productTable.getSelectionModel().selectedItemProperty().addListener((observable, previous, product) -> {
            productMenu.hide();
            toggleStatusItem.setText(product != null && !product.active() ? "Reactivar producto" : "Desactivar producto");
        });
        productTable.addEventFilter(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED,this::showProductActions);
        productTable.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.CONTEXT_MENU || event.getCode()==javafx.scene.input.KeyCode.F10 && event.isShiftDown()) {
                showProductActions(new javafx.scene.input.ContextMenuEvent(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED,0,0,0,0,true,new javafx.scene.input.PickResult(productTable,0,0)));
                event.consume();
            }
        });
        feedbackLabel.visibleProperty().bind(feedbackLabel.textProperty().isNotEmpty());
        feedbackLabel.managedProperty().bind(feedbackLabel.visibleProperty());
        searchField.textProperty().addListener((observable, previous, query) -> applySearch());
        includeInactiveCheckBox.selectedProperty().addListener((observable, previous, value) -> loadProducts(selectedId()));
        searchField.setOnAction(event -> {
            if (!productTable.getItems().isEmpty()) { productTable.getSelectionModel().selectFirst(); productTable.requestFocus(); }
        });
        loadProducts(0);
    }

    private void showProductActions(javafx.scene.input.ContextMenuEvent event) {
        productMenu.hide();
        javafx.scene.Node anchor=productTable;
        if(!event.isKeyboardTrigger()) {
            javafx.scene.Node node=event.getTarget() instanceof javafx.scene.Node target?target:null;
            while(node!=null && !(node instanceof TableRow<?>)) node=node.getParent();
            if(!(node instanceof TableRow<?> row) || row.isEmpty() || row.getTableView()!=productTable) {event.consume();return;}
            productTable.getSelectionModel().select((Product)row.getItem());
            productTable.getFocusModel().focus(row.getIndex());anchor=row;
        } else {
            int index=productTable.getSelectionModel().getSelectedIndex();
            if(index<0) {event.consume();return;}
            productTable.scrollTo(index);productTable.applyCss();productTable.layout();
            for(var node:productTable.lookupAll(".table-row-cell")) if(node instanceof TableRow<?> row && row.getIndex()==index && !row.isEmpty()) {anchor=row;break;}
        }
        productTable.requestFocus();
        if(event.isKeyboardTrigger()) {
            var bounds=anchor.localToScreen(anchor.getBoundsInLocal());
            if(bounds!=null) productMenu.show(anchor,bounds.getMinX()+16,bounds.getMinY()+Math.min(24,bounds.getHeight()));
        } else productMenu.show(anchor,event.getScreenX(),event.getScreenY());
        event.consume();
    }
    @Override public void onShown() { loadProducts(selectedId()); }
    private long selectedId() { Product product = productTable.getSelectionModel().getSelectedItem(); return product == null ? 0 : product.id(); }

    private void loadProducts(long selectedId) {
        try {
            categories = categoriesService.findAllCategories();
            // The local filter always works on the full set for this inactive-state filter.
            filteredProducts = new FilteredList<>(FXCollections.observableArrayList(products.findProducts("", includeInactiveCheckBox.isSelected())));
            productTable.setItems(filteredProducts); applySearch();
            filteredProducts.stream().filter(product -> product.id() == selectedId).findFirst()
                    .ifPresent(product -> productTable.getSelectionModel().select(product));
        } catch (RepositoryException exception) { showFeedback(exception.getMessage(), true); }
    }

    private void applySearch() {
        if (filteredProducts == null) { return; }
        String query = searchField.getText().strip().toLowerCase(Locale.ROOT);
        filteredProducts.setPredicate(product -> product.name().toLowerCase(Locale.ROOT).contains(query));
        TableReadability.money(priceColumn,filteredProducts,140);
        productCountLabel.setText(filteredProducts.size() + " productos");
        productPlaceholder.setText(!query.isEmpty()?"No hay coincidencias."
                : includeInactiveCheckBox.isSelected()?"Todavía no hay productos.":"No hay productos activos.");
    }

    @FXML private void manageStock() throws IOException {
        productMenu.hide();
        Product selected=productTable.getSelectionModel().getSelectedItem();
        if(selected!=null) App.<StockController>showProductTask("stock","Gestionar stock",controller -> controller.configure(selected));
    }
    @FXML private void newProduct() throws IOException { openProductForm(null); }
    @FXML private void editProduct() throws IOException {
        productMenu.hide();
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product != null) { openProductForm(product); }
    }
    private void openProductForm(Product product) throws IOException {
        App.<ProductFormController>showProductTask("product-form", product == null ? "Nuevo producto" : "Editar producto",
                controller -> controller.configure(product));
    }

    public void taskCompleted(long productId, String message) {
        loadProducts(productId > 0 ? productId : selectedId());
        showFeedback(message, false);
    }

    @FXML private void toggleProductStatus() {
        productMenu.hide();
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) { return; }
        String action = selected.active() ? "Desactivar" : "Reactivar";
        if (!Confirmations.confirm(productTable.getScene().getWindow(), action + " producto",
                action + " «" + selected.name() + "»? El historial de ventas se conserva.", action + " producto", selected.active())) { return; }
        try {
            products.setProductActive(selected.id(), !selected.active()); loadProducts(selected.id());
            showFeedback(selected.active() ? "Producto desactivado." : "Producto reactivado.", false);
        } catch (ValidationException | RepositoryException exception) { showFeedback(exception.getMessage(), true); }
    }

    @FXML private void openImport() throws IOException {
        App.<ProductImportController>showProductTask("product-import", "Importar Excel", controller -> { });
    }
    @FXML private void openReceiptImport() throws IOException {
        App.<ReceiptImportController>showProductTask("receipt-import", "Revisar ticket", controller -> { });
    }
    private void showFeedback(String message, boolean error) {
        feedbackLabel.setText(message); feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
        feedbackLabel.getStyleClass().add(error ? "feedback-error" : "feedback-success");
    }
    @FXML private void openDashboard() throws IOException { App.setRoot("primary"); }
    @FXML private void openCategories() throws IOException { App.setRoot("categories"); }
    @FXML private void openNewSale() throws IOException { App.setRoot("new-sale"); }
    @FXML private void openHistory() throws IOException { App.setRoot("history"); }
    @FXML private void openBackups() throws IOException {App.showBackups();}

}
