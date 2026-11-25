package pos;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import pos.model.Category;
import pos.model.PaymentMethod;
import pos.model.Product;
import pos.model.SaleDetail;
import pos.model.SalePayment;
import pos.model.SaleUnit;
import pos.repository.CategoryRepository;
import pos.repository.ProductRepository;
import pos.repository.RepositoryException;
import pos.repository.SaleRepository;
import pos.service.CategoryService;
import pos.service.ProductService;
import pos.service.SaleService;
import pos.service.ValidationException;

public class NewSaleController {
    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getIntegerInstance(new Locale("es", "PY"));

    private final ProductService productService =
            new ProductService(new ProductRepository(), new CategoryRepository());
    private final CategoryService categoryService =
            new CategoryService(new CategoryRepository());
    private final SaleService saleService = new SaleService(new SaleRepository());
    private final ObservableList<CartLine> cartLines =
            FXCollections.observableArrayList();
    private final BooleanProperty cartHasItems = new SimpleBooleanProperty(false);
    private final PauseTransition productSearchDelay =
            new PauseTransition(Duration.millis(250));

    private List<Category> categories = List.of();
    private Task<List<Product>> productSearchTask;
    private long productSearchGeneration;

    @FXML
    private Label saleDateLabel;
    @FXML
    private TableView<Product> availableProductsTable;
    @FXML
    private TableColumn<Product, String> availableNameColumn;
    @FXML
    private TableColumn<Product, String> availableCategoryColumn;
    @FXML
    private TableColumn<Product, String> availablePriceColumn;
    @FXML
    private TextField productSearchField;
    @FXML
    private TextField entryAmountField;
    @FXML
    private Label entryAmountLabel;
    @FXML
    private TableView<CartLine> cartTable;
    @FXML
    private TableColumn<CartLine, String> cartNameColumn;
    @FXML
    private TableColumn<CartLine, String> cartQuantityColumn;
    @FXML
    private TableColumn<CartLine, String> cartUnitPriceColumn;
    @FXML
    private TableColumn<CartLine, String> cartSubtotalColumn;
    @FXML
    private TextField cartEditAmountField;
    @FXML
    private Label cartCountLabel;
    @FXML
    private Label totalLabel;
    @FXML
    private ComboBox<PaymentMethod> primaryPaymentMethod;
    @FXML
    private VBox primaryCashBox;
    @FXML
    private TextField primaryTenderedField;
    @FXML
    private Label primaryPaymentSummary;
    @FXML
    private javafx.scene.control.CheckBox splitPaymentCheckBox;
    @FXML
    private VBox secondaryPaymentBox;
    @FXML
    private ComboBox<PaymentMethod> secondaryPaymentMethod;
    @FXML
    private TextField secondaryAmountField;
    @FXML
    private VBox secondaryCashBox;
    @FXML
    private TextField secondaryTenderedField;
    @FXML
    private Label secondaryPaymentSummary;
    @FXML
    private Label feedbackLabel;
    @FXML
    private javafx.scene.control.Button completeSaleButton;

    @FXML
    public void initialize() {
        saleDateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", new Locale("es", "PY"))));
        categories = categoryService.findAllCategories();
        configureProductTable();
        configureCartTable();
        configurePaymentControls();
        configureIntegerInput(entryAmountField);
        configureIntegerInput(cartEditAmountField);
        configureIntegerInput(primaryTenderedField);
        configureIntegerInput(secondaryAmountField);
        configureIntegerInput(secondaryTenderedField);

        productSearchDelay.setOnFinished(event ->
                searchAvailableProducts(
                        productSearchField.getText(),
                        productSearchGeneration));
        productSearchField.textProperty().addListener(
                (observable, previous, query) -> scheduleProductSearch());
        availableProductsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, product) -> selectAvailableProduct(product));
        cartTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, line) -> selectCartLine(line));
        cartLines.addListener((javafx.collections.ListChangeListener<CartLine>) change ->
                updateCartSummary());
        primaryPaymentMethod.valueProperty().addListener(
                (observable, previous, method) -> updatePaymentControls());
        secondaryPaymentMethod.valueProperty().addListener(
                (observable, previous, method) -> updatePaymentControls());
        splitPaymentCheckBox.selectedProperty().addListener(
                (observable, previous, selected) -> updatePaymentControls());
        secondaryAmountField.textProperty().addListener(
                (observable, previous, amount) -> updatePaymentSummary());
        primaryTenderedField.textProperty().addListener(
                (observable, previous, amount) -> updatePaymentSummary());
        secondaryTenderedField.textProperty().addListener(
                (observable, previous, amount) -> updatePaymentSummary());

        cartTable.setItems(cartLines);
        primaryPaymentMethod.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        secondaryPaymentMethod.setItems(FXCollections.observableArrayList(
                PaymentMethod.CARD, PaymentMethod.TRANSFER, PaymentMethod.CASH));
        primaryPaymentMethod.setCellFactory(list -> new PaymentMethodCell());
        primaryPaymentMethod.setButtonCell(new PaymentMethodCell());
        secondaryPaymentMethod.setCellFactory(list -> new PaymentMethodCell());
        secondaryPaymentMethod.setButtonCell(new PaymentMethodCell());
        primaryPaymentMethod.getSelectionModel().select(PaymentMethod.CASH);
        secondaryPaymentMethod.getSelectionModel().select(PaymentMethod.TRANSFER);
        completeSaleButton.disableProperty().bind(cartHasItems.not());

        scheduleProductSearch();
        updateCartSummary();
        updatePaymentControls();
    }

    @FXML
    private void addSelectedProduct() {
        Product product = availableProductsTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showFeedback("Selecciona un producto para agregarlo al carrito.", true);
            return;
        }

        try {
            int amount = readPositiveInteger(
                    entryAmountField.getText(),
                    product.saleUnit() == SaleUnit.UNIT
                            ? "La cantidad"
                            : "El peso en gramos");
            CartLine existing = cartLines.stream()
                    .filter(line -> line.product().id() == product.id())
                    .findFirst()
                    .orElse(null);

            if (existing == null) {
                cartLines.add(createCartLine(product, amount));
            } else {
                int combinedAmount = Math.addExact(existing.amount(), amount);
                int index = cartLines.indexOf(existing);
                cartLines.set(index, createCartLine(product, combinedAmount));
            }

            entryAmountField.clear();
            showFeedback(product.name() + " agregado al carrito.", false);
        } catch (ValidationException | ArithmeticException exception) {
            showFeedback(
                    exception instanceof ValidationException
                            ? exception.getMessage()
                            : "La cantidad total supera el límite permitido.",
                    true);
        }
    }

    @FXML
    private void updateSelectedLine() {
        CartLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showFeedback("Selecciona una línea del carrito para actualizarla.", true);
            return;
        }

        try {
            int amount = readPositiveInteger(
                    cartEditAmountField.getText(),
                    selected.product().saleUnit() == SaleUnit.UNIT
                            ? "La cantidad"
                            : "El peso en gramos");
            int index = cartLines.indexOf(selected);
            cartLines.set(index, createCartLine(selected.product(), amount));
            showFeedback("Cantidad actualizada.", false);
        } catch (ValidationException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void removeSelectedLine() {
        CartLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showFeedback("Selecciona una línea del carrito para quitarla.", true);
            return;
        }

        cartLines.remove(selected);
        cartEditAmountField.clear();
        showFeedback("Producto quitado del carrito.", false);
    }

    @FXML
    private void completeSale() {
        try {
            long total = cartTotal();
            List<SalePayment> payments = collectPayments(total);
            List<SaleDetail> details = cartLines.stream()
                    .map(line -> line.product().saleUnit() == SaleUnit.UNIT
                            ? new SaleDetail(line.product().id(), line.amount(), null)
                            : new SaleDetail(line.product().id(), null, line.amount()))
                    .toList();

            long saleId = saleService.createSale(details, payments);
            String ticketNumber = saleService.findTicketNumber(saleId);
            resetSale();
            try {
                App.showTicketPreview(saleId);
            } catch (IOException exception) {
                showFeedback(
                        "Venta guardada. Ticket N.° " + ticketNumber + " — "
                                + formatMoney(total)
                                + ". No se pudo abrir la vista previa del ticket.",
                        true);
            }
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void clearCart() {
        cartLines.clear();
        showFeedback("Carrito vaciado.", false);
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
    private void openCategories() throws IOException {
        App.setRoot("categories");
    }

    @FXML
    private void openHistory() throws IOException {
        App.setRoot("history");
    }

    private void configureProductTable() {
        availableNameColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        availableCategoryColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(categoryName(cell.getValue().categoryId())));
        availablePriceColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatProductPrice(cell.getValue())));
    }

    private void configureCartTable() {
        cartNameColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().product().name()));
        cartQuantityColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(formatAmount(cell.getValue())));
        cartUnitPriceColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(formatProductPrice(cell.getValue().product())));
        cartSubtotalColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().subtotal())));
    }

    private void configurePaymentControls() {
        secondaryPaymentBox.visibleProperty().bind(splitPaymentCheckBox.selectedProperty());
        secondaryPaymentBox.managedProperty().bind(splitPaymentCheckBox.selectedProperty());
        primaryCashBox.visibleProperty().bind(
                primaryPaymentMethod.valueProperty().isEqualTo(PaymentMethod.CASH));
        primaryCashBox.managedProperty().bind(primaryCashBox.visibleProperty());
        secondaryCashBox.visibleProperty().bind(
                secondaryPaymentMethod.valueProperty().isEqualTo(PaymentMethod.CASH)
                        .and(splitPaymentCheckBox.selectedProperty()));
        secondaryCashBox.managedProperty().bind(secondaryCashBox.visibleProperty());
    }

    private void configureIntegerInput(TextField field) {
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));
    }

    private void scheduleProductSearch() {
        productSearchGeneration++;
        if (productSearchTask != null) {
            productSearchTask.cancel();
        }
        productSearchDelay.playFromStart();
    }

    private void searchAvailableProducts(String query, long requestGeneration) {
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() {
                return productService.searchActiveProducts(query);
            }
        };
        productSearchTask = task;
        task.setOnSucceeded(event -> {
            if (productSearchTask == task) {
                productSearchTask = null;
            }
            if (requestGeneration == productSearchGeneration) {
                availableProductsTable.setItems(
                        FXCollections.observableArrayList(task.getValue()));
            }
        });
        task.setOnFailed(event -> {
            if (productSearchTask == task) {
                productSearchTask = null;
            }
            if (requestGeneration == productSearchGeneration) {
                Throwable failure = task.getException();
                String message = failure.getMessage();
                showFeedback(
                        message == null ? "No se pudieron buscar los productos." : message,
                        true);
            }
        });
        Thread searchThread = new Thread(task, "pos-product-search");
        searchThread.setDaemon(true);
        searchThread.start();
    }

    private void selectAvailableProduct(Product product) {
        if (product == null) {
            entryAmountLabel.setText("Cantidad *");
            entryAmountField.setPromptText("Ej. 1");
            return;
        }
        boolean byUnit = product.saleUnit() == SaleUnit.UNIT;
        entryAmountLabel.setText(byUnit ? "Cantidad *" : "Peso en gramos *");
        entryAmountField.setPromptText(byUnit ? "Ej. 1" : "Ej. 250");
        entryAmountField.setText(byUnit ? "1" : "");
        entryAmountField.requestFocus();
    }

    private void selectCartLine(CartLine line) {
        cartEditAmountField.setText(line == null ? "" : Integer.toString(line.amount()));
        if (line != null) {
            cartEditAmountField.setPromptText(
                    line.product().saleUnit() == SaleUnit.UNIT
                            ? "Cantidad"
                            : "Peso en gramos");
        }
    }

    private CartLine createCartLine(Product product, int amount) {
        long subtotal;
        if (product.saleUnit() == SaleUnit.UNIT) {
            subtotal = Math.multiplyExact(product.unitPrice().longValueExact(), amount);
        } else {
            subtotal = BigDecimal.valueOf(product.pricePerKg().longValueExact())
                    .multiply(BigDecimal.valueOf(amount))
                    .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP)
                    .longValueExact();
        }
        return new CartLine(product, amount, subtotal);
    }

    private List<SalePayment> collectPayments(long total) {
        if (primaryPaymentMethod.getValue() == null) {
            throw new ValidationException("Selecciona el medio de pago");
        }

        List<SalePayment> payments = new ArrayList<>();
        if (!splitPaymentCheckBox.isSelected()) {
            payments.add(new SalePayment(
                    primaryPaymentMethod.getValue(),
                    total,
                    primaryPaymentMethod.getValue() == PaymentMethod.CASH
                            ? readOptionalLong(primaryTenderedField, "El efectivo recibido")
                            : null));
            return payments;
        }

        if (secondaryPaymentMethod.getValue() == null) {
            throw new ValidationException("Selecciona el segundo medio de pago");
        }
        long secondaryAmount = readPositiveLong(
                secondaryAmountField.getText(),
                "El importe del segundo medio");
        long primaryAmount = total - secondaryAmount;
        if (primaryAmount <= 0) {
            throw new ValidationException(
                    "El segundo medio debe ser menor que el total de la venta");
        }

        PaymentMethod primaryMethod = primaryPaymentMethod.getValue();
        PaymentMethod secondaryMethod = secondaryPaymentMethod.getValue();
        payments.add(new SalePayment(
                primaryMethod,
                primaryAmount,
                primaryMethod == PaymentMethod.CASH
                        ? readOptionalLong(primaryTenderedField, "El efectivo recibido")
                        : null));
        payments.add(new SalePayment(
                secondaryMethod,
                secondaryAmount,
                secondaryMethod == PaymentMethod.CASH
                        ? readOptionalLong(secondaryTenderedField, "El efectivo recibido")
                        : null));
        return payments;
    }

    private void updateCartSummary() {
        long total = cartTotal();
        cartHasItems.set(!cartLines.isEmpty());
        totalLabel.setText(formatMoney(total));
        cartCountLabel.setText(cartLines.size() + " líneas");
        updatePaymentSummary();
    }

    private void updatePaymentControls() {
        updatePaymentSummary();
    }

    private void updatePaymentSummary() {
        long total = cartTotal();
        PaymentMethod firstMethod = primaryPaymentMethod.getValue();
        long firstAmount = total;

        if (splitPaymentCheckBox.isSelected()) {
            Long secondAmount = parseOptionalLong(secondaryAmountField.getText());
            firstAmount = secondAmount == null ? total : total - secondAmount;
            secondaryPaymentSummary.setText(
                    secondAmount == null
                            ? "Ingresa el importe de "
                                    + paymentMethodName(secondaryPaymentMethod.getValue()) + "."
                            : paymentMethodName(secondaryPaymentMethod.getValue())
                                    + ": " + formatMoney(secondAmount));
            updateTenderSummary(
                    secondaryPaymentSummary,
                    secondaryPaymentMethod.getValue(),
                    secondAmount,
                    secondaryTenderedField.getText());
        }

        String firstSummary = paymentMethodName(firstMethod) + " aplicado: "
                + formatMoney(Math.max(0, firstAmount));
        primaryPaymentSummary.setText(firstSummary);
        updateTenderSummary(
                primaryPaymentSummary,
                firstMethod,
                Math.max(0, firstAmount),
                primaryTenderedField.getText());
    }

    private void updateTenderSummary(
            Label label,
            PaymentMethod method,
            Long applied,
            String tenderedText) {
        if (method != PaymentMethod.CASH || applied == null) {
            return;
        }
        Long tendered = parseOptionalLong(tenderedText);
        if (tendered == null) {
            label.setText(label.getText() + " · ingresa el efectivo recibido.");
        } else if (tendered < applied) {
            label.setText(label.getText()
                    + " · falta " + formatMoney(applied - tendered) + ".");
        } else {
            label.setText(label.getText()
                    + " · vuelto " + formatMoney(tendered - applied) + ".");
        }
    }

    private long cartTotal() {
        long total = 0;
        for (CartLine line : cartLines) {
            total = Math.addExact(total, line.subtotal());
        }
        return total;
    }

    private String categoryName(long categoryId) {
        return categories.stream()
                .filter(category -> category.id() == categoryId)
                .map(Category::name)
                .findFirst()
                .orElse("Sin categoría");
    }

    private String formatProductPrice(Product product) {
        BigDecimal price = product.saleUnit() == SaleUnit.UNIT
                ? product.unitPrice()
                : product.pricePerKg();
        if (price == null) {
            return "—";
        }
        return formatMoney(price.longValue()) + (product.saleUnit() == SaleUnit.UNIT
                ? " / und."
                : " / kg");
    }

    private String formatAmount(CartLine line) {
        return line.product().saleUnit() == SaleUnit.UNIT
                ? line.amount() + " und."
                : line.amount() + " g";
    }

    private String formatMoney(long amount) {
        return CURRENCY_FORMAT.format(amount) + " ₲";
    }

    private String paymentMethodName(PaymentMethod method) {
        if (method == null) {
            return "Primer medio";
        }
        return switch (method) {
            case CASH -> "Efectivo";
            case CARD -> "Tarjeta";
            case TRANSFER -> "Transferencia";
        };
    }

    private int readPositiveInteger(String value, String label) {
        long amount = readPositiveLong(value, label);
        if (amount > Integer.MAX_VALUE) {
            throw new ValidationException(label + " es demasiado grande");
        }
        return (int) amount;
    }

    private long readPositiveLong(String value, String label) {
        Long amount = parseOptionalLong(value);
        if (amount == null || amount <= 0) {
            throw new ValidationException(label + " debe ser mayor que cero");
        }
        return amount;
    }

    private long readOptionalLong(TextField field, String label) {
        Long amount = parseOptionalLong(field.getText());
        if (amount == null || amount < 0) {
            throw new ValidationException(label + " debe ser un importe válido");
        }
        return amount;
    }

    private Long parseOptionalLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void resetSale() {
        cartLines.clear();
        primaryTenderedField.clear();
        secondaryTenderedField.clear();
        secondaryAmountField.clear();
        splitPaymentCheckBox.setSelected(false);
        primaryPaymentMethod.getSelectionModel().select(PaymentMethod.CASH);
        secondaryPaymentMethod.getSelectionModel().select(PaymentMethod.TRANSFER);
        productSearchField.clear();
        entryAmountField.clear();
    }

    private void showFeedback(String message, boolean error) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
        if (message != null && !message.isBlank()) {
            feedbackLabel.getStyleClass().add(error ? "feedback-error" : "feedback-success");
        }
    }

    private static final class PaymentMethodCell extends ListCell<PaymentMethod> {
        @Override
        protected void updateItem(PaymentMethod method, boolean empty) {
            super.updateItem(method, empty);
            setText(empty || method == null ? null : switch (method) {
                case CASH -> "Efectivo";
                case CARD -> "Tarjeta";
                case TRANSFER -> "Transferencia";
            });
        }
    }

    private record CartLine(Product product, int amount, long subtotal) {
    }
}
