package pos.controller;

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
import pos.App;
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

public class NewSaleController implements pos.ui.WorkspaceScreen {
    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getIntegerInstance(new Locale("es", "PY"));

    private final ProductService productService;

    public NewSaleController() {
        this(new ProductService(new ProductRepository(),new CategoryRepository()));
    }

    public NewSaleController(ProductService productService) {
        this.productService=java.util.Objects.requireNonNull(productService);
    }
    private final CategoryService categoryService =
            new CategoryService(new CategoryRepository());
    private final SaleService saleService = new SaleService(new SaleRepository());
    private final ObservableList<CartLine> cartLines =
            FXCollections.observableArrayList();
    private final PauseTransition productSearchDelay =
            new PauseTransition(Duration.millis(250));

    private List<Category> categories = List.of();
    private Task<List<Product>> productSearchTask;
    private long productSearchGeneration;
    private long loadedSearchGeneration=-1,activeSearchGeneration=-1,pendingSearchSelection=-1;
    @FXML private Label productSearchPlaceholder;
    private final BooleanProperty checkoutReady=new SimpleBooleanProperty(false);
    private boolean saving,enterHeld,checkoutEnterConsumed;
    private long lastSaleId;
    private CheckoutReview approvedReview;
    private record CheckoutReview(List<SaleDetail> details,List<SalePayment> payments,long total,List<String> shortages) { }
    @FXML private javafx.scene.control.ScrollPane saleWorkPane,checkoutReviewPane;
    @FXML private Label checkoutHintLabel,reviewPaymentsLabel,reviewStockLabel;
    @FXML private javafx.scene.control.Button lastTicketButton;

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
    private Label feedbackLabel;
    @FXML private Label stockWarningLabel;
    @FXML private Label selectedProductLabel, changeCaption, changeAmountLabel, entryFeedbackLabel;
    @FXML private javafx.scene.layout.VBox keyboardHelpLabel;
    @FXML private javafx.scene.control.Button saleHelpButton;
    @FXML private TableView<CartLine> reviewTable;
    @FXML private TableColumn<CartLine,String> reviewProductColumn,reviewAmountColumn,reviewSubtotalColumn;
    @FXML private VBox changeBox;
    @FXML private javafx.scene.layout.HBox cartEditRow;
    @FXML private javafx.scene.control.Button updateCartLineButton,removeCartLineButton;
    @FXML private TableColumn<Product,String> availableStockColumn;
    @FXML
    private javafx.scene.control.Button completeSaleButton;

    @FXML
    public void initialize() {
        availableProductsTable.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        cartTable.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        saleDateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", new Locale("es", "PY"))));
        categories = categoryService.findAllCategories();
        configureProductTable();
        configureCartTable();
        var cartSelection=cartTable.getSelectionModel().selectedItemProperty();
        cartEditRow.visibleProperty().bind(cartSelection.isNotNull());cartEditRow.managedProperty().bind(cartEditRow.visibleProperty());
        cartEditAmountField.disableProperty().bind(cartSelection.isNull());
        updateCartLineButton.disableProperty().bind(cartSelection.isNull());removeCartLineButton.disableProperty().bind(cartSelection.isNull());
        cartTable.setOnKeyPressed(event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ENTER && cartSelection.get()!=null) {
                event.consume();focusPaymentControl(cartEditAmountField);
            } else if(event.getCode()==javafx.scene.input.KeyCode.ESCAPE && cartSelection.get()!=null) {
                event.consume();closeCartEditor();
            }
        });
        cartEditAmountField.setOnKeyPressed(event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ESCAPE) {event.consume();closeCartEditor();}
        });
        reviewTable.setItems(cartLines);
        reviewTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        reviewProductColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().product().name()));
        reviewAmountColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatAmount(cell.getValue())));
        reviewSubtotalColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatMoney(cell.getValue().subtotal())));
        reviewProductColumn.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            private final Label name=new Label();
            {
                name.setWrapText(true);
                name.prefWidthProperty().bind(column.widthProperty().subtract(18));
            }
            @Override protected void updateItem(String value,boolean empty) {
                super.updateItem(value,empty);setText(null);name.setText(empty?"":value);setGraphic(empty?null:name);
                setTooltip(empty||value==null?null:new javafx.scene.control.Tooltip(value));
            }
        });
        entryAmountField.textProperty().addListener((o,old,value) -> showEntryProblem(""));
        cartEditAmountField.textProperty().addListener((o,old,value) -> showFeedback("",false));
        configurePaymentControls();
        configureIntegerInput(entryAmountField);
        configureIntegerInput(cartEditAmountField);
        configureIntegerInput(primaryTenderedField);
        configureIntegerInput(secondaryAmountField);
        configureIntegerInput(secondaryTenderedField);
        primaryTenderedField.setOnAction(event -> reviewOrComplete());
        secondaryTenderedField.setOnAction(event -> reviewOrComplete());
        secondaryAmountField.setOnAction(event -> reviewOrComplete());

        productSearchDelay.setOnFinished(event ->
                searchAvailableProducts(
                        productSearchField.getText(),
                        productSearchGeneration));
        productSearchField.textProperty().addListener(
                (observable, previous, query) -> {setKeyboardHelpVisible(false);scheduleProductSearch();});
        productSearchField.setOnAction(event -> chooseSearchResult());
        productSearchField.setOnKeyPressed(event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.DOWN && loadedSearchGeneration==productSearchGeneration
                    && !availableProductsTable.getItems().isEmpty()) {
                event.consume();setKeyboardHelpVisible(false);availableProductsTable.getSelectionModel().selectFirst();availableProductsTable.requestFocus();
            }
        });
        availableProductsTable.setOnKeyPressed(event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ENTER && !event.isAltDown() && !event.isControlDown() && !event.isMetaDown()) {
                event.consume();focusSelectedQuantity();
            }
        });
        availableProductsTable.setOnMouseClicked(event -> {
            if(event.getButton()!=javafx.scene.input.MouseButton.PRIMARY) return;
            var node=event.getTarget() instanceof javafx.scene.Node target?target:null;
            while(node!=null && node!=availableProductsTable) {
                if(node instanceof javafx.scene.control.TableRow<?> row && !row.isEmpty()
                        && row.getIndex()==availableProductsTable.getSelectionModel().getSelectedIndex()) {
                    focusSelectedQuantity();break;
                }
                node=node.getParent();
            }
        });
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
        completeSaleButton.disableProperty().bind(checkoutReady.not());
        installCheckoutKeys();

        scheduleProductSearch();
        updateCartSummary();
        updatePaymentControls();
    }

    @FXML
    private void addSelectedProduct() {
        showFeedback("",false);
        Product product = availableProductsTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showEntryProblem("Selecciona un producto.");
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
                cartLines.add(checkedCartLine(product,amount,null));
            } else {
                int combinedAmount = Math.addExact(existing.amount(), amount);
                int index = cartLines.indexOf(existing);
                cartLines.set(index,checkedCartLine(product,combinedAmount,existing));
            }

            entryAmountField.clear();
            showEntryProblem("");showFeedback("",false);
            productSearchField.clear();productSearchField.requestFocus();
        } catch (ValidationException | ArithmeticException exception) {
            showEntryProblem(
                    exception instanceof ValidationException
                            ? exception.getMessage()
                            : "La cantidad o el importe supera el límite permitido.");
            entryAmountField.requestFocus();entryAmountField.selectAll();
        }
    }

    @FXML
    private void updateSelectedLine() {
        showEntryProblem("");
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
            cartLines.set(index,checkedCartLine(selected.product(),amount,selected));
            showFeedback("",false);cartTable.requestFocus();
        } catch(ValidationException|ArithmeticException exception) {
            showFeedback(exception instanceof ValidationException?exception.getMessage():"El importe supera el límite permitido.",true);
            focusPaymentControl(cartEditAmountField);
        }
    }

    @FXML
    private void removeSelectedLine() {
        CartLine selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showFeedback("Selecciona una línea del carrito para quitarla.", true);
            return;
        }

        cartLines.remove(selected);closeCartEditor();
        showFeedback("",false);
    }

    private List<Product> refreshCheckoutProducts() {
        try {
            var currentProducts = productService.findProducts("", true).stream()
                    .collect(java.util.stream.Collectors.toMap(Product::id, product -> product));
            var refreshed = new ArrayList<CartLine>();
            boolean changed = false;
            for (var line : cartLines) {
                Product current = currentProducts.get(line.product().id());
                if (current == null || !current.active()) {
                    throw new ValidationException("El producto «" + line.product().name() + "» ya no está activo. Quítalo del carrito antes de cobrar.");
                }
                if (current.saleUnit() != line.product().saleUnit()) {
                    throw new ValidationException("Cambió la modalidad de «" + current.name() + "». Quítalo y vuelve a agregarlo antes de cobrar.");
                }
                CartLine updated = createCartLine(current, line.amount());
                changed |= updated.subtotal() != line.subtotal() || !current.name().equals(line.product().name());
                refreshed.add(updated);
            }
            long refreshedTotal=0;
            for(var line:refreshed) refreshedTotal=Math.addExact(refreshedTotal,line.subtotal());
            if (changed) {
                cartLines.setAll(refreshed);
                throw new ValidationException("El catálogo cambió. Revisa el nuevo total.");
            }
            return new ArrayList<>(currentProducts.values());
        } catch(ArithmeticException exception) {
            throw new ValidationException("Los precios actuales superan el límite del carrito. Reduce las cantidades antes de cobrar.");
        }
    }

    private List<SaleDetail> checkoutDetails() {
        return cartLines.stream().map(line -> line.product().saleUnit()==SaleUnit.UNIT
                ? new SaleDetail(line.product().id(),line.amount(),null):new SaleDetail(line.product().id(),null,line.amount())).toList();
    }

    private List<SalePayment> validatedCheckoutPayments() {
        if(cartLines.isEmpty() || cartTotal()<=0) throw new ValidationException("Agrega productos antes de cobrar.");
        var payments=collectPayments(cartTotal());
        saleService.validateSale(checkoutDetails(),payments);
        return payments;
    }

    @FXML private void reviewOrComplete() {
        if(saving) return;
        if(approvedReview!=null) {completeSale();return;}
        try {
            var payments=validatedCheckoutPayments();
            var current=refreshCheckoutProducts();
            var details=checkoutDetails();
            var shortages=pos.service.StockService.shortages(details,current);
            approvedReview=new CheckoutReview(List.copyOf(details),List.copyOf(payments),cartTotal(),List.copyOf(shortages));
            String paymentText;
            if(payments.size()==1) {
                var payment=payments.getFirst();
                paymentText=paymentMethodName(payment.method())+(payment.method()==PaymentMethod.CASH?" · Recibido "+formatMoney(payment.tenderedAmount()):"");
            } else {
                paymentText=payments.stream().map(payment -> paymentMethodName(payment.method())+"  "+formatMoney(payment.appliedAmount())
                        +(payment.method()==PaymentMethod.CASH?" · Recibido "+formatMoney(payment.tenderedAmount()):""))
                        .collect(java.util.stream.Collectors.joining("\n"));
            }
            reviewPaymentsLabel.setText(paymentText);
            reviewStockLabel.setText(shortages.isEmpty()?"":String.join("\n",shortages)+"\nSe venderá con saldo negativo.");
            reviewStockLabel.setVisible(!shortages.isEmpty());reviewStockLabel.setManaged(!shortages.isEmpty());
            saleWorkPane.setVisible(false);saleWorkPane.setManaged(false);
            checkoutReviewPane.setVisible(true);checkoutReviewPane.setManaged(true);
            completeSaleButton.setText(shortages.isEmpty()?"Confirmar venta (Enter)":"Vender con faltante (Enter)");
            clearCheckoutHint();
            checkoutReviewPane.requestFocus();
        } catch(ValidationException|RepositoryException exception) {
            invalidateCheckoutReview();showCheckoutProblem(exception.getMessage());focusIncompletePayment();
        }
    }

    private void focusIncompletePayment() {
        if(cartLines.isEmpty()) return;
        if(primaryPaymentMethod.getValue()==null) {focusPaymentControl(primaryPaymentMethod);return;}
        long first=cartTotal();
        if(splitPaymentCheckBox.isSelected()) {
            Long second=parseOptionalLong(secondaryAmountField.getText());
            if(secondaryPaymentMethod.getValue()==null || secondaryPaymentMethod.getValue()==primaryPaymentMethod.getValue()) {focusPaymentControl(secondaryPaymentMethod);return;}
            if(second==null || second<=0 || second>=first) {focusPaymentControl(secondaryAmountField);return;}
            first-=second;
            if(secondaryPaymentMethod.getValue()==PaymentMethod.CASH) {
                Long cash=parseOptionalLong(secondaryTenderedField.getText());
                if(cash==null || cash<second) {focusPaymentControl(secondaryTenderedField);return;}
            }
        }
        if(primaryPaymentMethod.getValue()==PaymentMethod.CASH) {
            Long cash=parseOptionalLong(primaryTenderedField.getText());
            if(cash==null || cash<first) {focusPaymentControl(primaryTenderedField);}
        }
    }

    private void completeSale() {
        if(saving || cartLines.isEmpty() || approvedReview==null) return;
        saving=true;checkoutReady.set(false);
        String failureMessage=null;
        try {
            var currentProducts=refreshCheckoutProducts();
            long total=cartTotal();
            var payments=validatedCheckoutPayments();var details=checkoutDetails();
            var shortages=pos.service.StockService.shortages(details,currentProducts);
            if(approvedReview!=null && (!approvedReview.details().equals(details) || !approvedReview.payments().equals(payments)
                    || approvedReview.total()!=total || !approvedReview.shortages().equals(shortages)))
                throw new ValidationException("El cobro o el stock cambió. Revisa otra vez antes de confirmar.");
            var saved=saleService.createSaleWithReceipt(details,payments);
            lastSaleId=saved.id();
            resetSale();
            scheduleProductSearch();
            lastTicketButton.setVisible(true);lastTicketButton.setManaged(true);
            checkoutHintLabel.setVisible(true);checkoutHintLabel.setManaged(true);
            checkoutHintLabel.setText("Venta "+saved.ticketNumber()+" guardada.");
            try { App.showTicketPreview(lastSaleId); }
            catch(IOException|RepositoryException exception) {
                showCheckoutProblem("La venta está guardada, pero no se pudo abrir el ticket. Puedes reintentar con Último ticket o buscarlo en Historial.");
            }
        } catch(ValidationException|RepositoryException exception) {
            failureMessage=exception.getMessage();invalidateCheckoutReview();
        } finally {
            saving=false;
            updateCheckoutReadiness();
            if(failureMessage!=null) {showCheckoutProblem(failureMessage);focusIncompletePayment();}
        }
    }

    @FXML private void openLastTicket() {
        if(lastSaleId<=0 || saving) return;
        try {App.showTicketPreview(lastSaleId);}
        catch(IOException|RepositoryException exception) {showCheckoutProblem("La venta está guardada, pero no se pudo abrir el ticket. Puedes buscarlo en Historial.");}
    }

    private void invalidateCheckoutReview() {
        approvedReview=null;
        checkoutReviewPane.setVisible(false);checkoutReviewPane.setManaged(false);
        saleWorkPane.setVisible(true);saleWorkPane.setManaged(true);
        completeSaleButton.setText("Revisar cobro");
    }

    @FXML private void cancelCheckoutReview() {
        if(saving) return;
        invalidateCheckoutReview();updateCheckoutReadiness();
        if(primaryPaymentMethod.getValue()==PaymentMethod.CASH) focusPaymentControl(primaryTenderedField);
        else if(splitPaymentCheckBox.isSelected() && secondaryPaymentMethod.getValue()==PaymentMethod.CASH) focusPaymentControl(secondaryTenderedField);
        else completeSaleButton.requestFocus();
    }

    private void updateCheckoutReadiness() {
        checkoutReady.set(false);
        if(saving || cartLines.isEmpty()) return;
        try {validatedCheckoutPayments();checkoutReady.set(true);}
        catch(ValidationException exception) { /* Readiness is enforced without announcing an error before an attempt. */ }
    }

    private void clearCheckoutHint() {
        checkoutHintLabel.setText("");checkoutHintLabel.setVisible(false);checkoutHintLabel.setManaged(false);
    }

    private void showCheckoutProblem(String message) {
        if(changeBox.isVisible() && "Falta recibir".equals(changeCaption.getText()) && message!=null && message.toLowerCase(Locale.ROOT).contains("efectivo")) {
            clearCheckoutHint();return; // The amount missing is already visible in the payment result.
        }
        if(splitPaymentCheckBox.isSelected() && !primaryPaymentSummary.getText().startsWith("Primer pago:")) {
            primaryPaymentSummary.setVisible(false);primaryPaymentSummary.setManaged(false);
        }
        checkoutHintLabel.setText(message);checkoutHintLabel.setVisible(true);checkoutHintLabel.setManaged(true);
    }

    private void showEntryProblem(String message) {
        entryFeedbackLabel.setText(message);
        boolean visible=message!=null && !message.isBlank();
        entryFeedbackLabel.setVisible(visible);entryFeedbackLabel.setManaged(visible);
    }

    @FXML private void toggleKeyboardHelp() {
        setKeyboardHelpVisible(!keyboardHelpLabel.isVisible());
    }

    private void setKeyboardHelpVisible(boolean show) {
        keyboardHelpLabel.setVisible(show);keyboardHelpLabel.setManaged(show);
        availableProductsTable.setVisible(!show);availableProductsTable.setManaged(!show);
        saleHelpButton.setText(show?"Ocultar atajos":"Atajos");
        saleHelpButton.setAccessibleHelp(show?"Ayuda de teclado abierta":"Ayuda de teclado cerrada");
    }

    private boolean isCheckoutTarget(Object target) {
        if(!(target instanceof javafx.scene.Node node)) return false;
        while(node!=null) {
            if(node==primaryTenderedField || node==secondaryTenderedField || node==secondaryAmountField
                    || node==completeSaleButton || node==checkoutReviewPane) return true;
            node=node.getParent();
        }
        return false;
    }

    private void focusPaymentControl(javafx.scene.control.Control control) {
        pos.ui.ScrollFocus.focus(saleWorkPane,control);
    }

    private void closeCartEditor() {
        cartTable.getSelectionModel().clearSelection();cartEditAmountField.clear();showFeedback("",false);cartTable.requestFocus();
    }

    private void focusCheckout() {
        pendingSearchSelection=-1;
        if(saving) return;
        if(approvedReview!=null) {checkoutReviewPane.requestFocus();return;}
        if(cartLines.isEmpty()) {
            showCheckoutProblem("Agrega al menos un producto antes de pasar al cobro.");productSearchField.requestFocus();return;
        }
        if(!checkoutReady.get()) {focusIncompletePayment();return;}
        if(primaryPaymentMethod.getValue()==PaymentMethod.CASH) {focusPaymentControl(primaryTenderedField);}
        else if(splitPaymentCheckBox.isSelected() && secondaryPaymentMethod.getValue()==PaymentMethod.CASH) {focusPaymentControl(secondaryTenderedField);}
        else completeSaleButton.requestFocus();
    }

    private void installCheckoutKeys() {
        var root=completeSaleButton.getParent();
        while(root.getParent()!=null) root=root.getParent();
        root.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.F4 && !event.isAltDown() && !event.isControlDown() && !event.isMetaDown()) {
                event.consume();focusCheckout();return;
            }
            if(event.getCode()==javafx.scene.input.KeyCode.ESCAPE && approvedReview!=null) {
                event.consume();cancelCheckoutReview();return;
            }
            if(event.getCode()!=javafx.scene.input.KeyCode.ENTER || event.isControlDown() || event.isAltDown() || event.isMetaDown()) return;
            if(enterHeld) {event.consume();return;}
            enterHeld=true;checkoutEnterConsumed=isCheckoutTarget(event.getTarget());
            if(checkoutEnterConsumed) {event.consume();reviewOrComplete();}
        });
        root.addEventFilter(javafx.scene.input.KeyEvent.KEY_RELEASED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ENTER && enterHeld) {
                enterHeld=false;
                if(checkoutEnterConsumed) event.consume();
                checkoutEnterConsumed=false;
            }
        });
    }

    @FXML
    private void clearCart() {
        if (cartLines.isEmpty() || !pos.ui.Confirmations.confirm(cartTable.getScene().getWindow(),
                "Vaciar carrito", "Se quitarán todos los productos de esta venta pendiente.", "Vaciar carrito", true)) { return; }
        resetSale();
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
        availableStockColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(pos.model.StockAmounts.format(cell.getValue().stockAmount(),cell.getValue().saleUnit())));
        availableNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().name()+"\n"+categoryName(cell.getValue().categoryId())
                        +"\nDisponible: "+pos.model.StockAmounts.format(
                                cell.getValue().stockAmount(),cell.getValue().saleUnit())));
        availableCategoryColumn.setVisible(false);
        availableStockColumn.setVisible(false);
        pos.ui.TableReadability.wrap(availableNameColumn);
        pos.ui.TableReadability.flexible(availableProductsTable,availableNameColumn,145);
        availableCategoryColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(categoryName(cell.getValue().categoryId())));
        availablePriceColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatProductPrice(cell.getValue())));
    }

    private void configureCartTable() {
        cartNameColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().product().name()+"\n"+formatAmount(cell.getValue())+" · "+formatProductPrice(cell.getValue().product())));
        pos.ui.TableReadability.wrap(cartNameColumn);
        pos.ui.TableReadability.flexible(cartTable,cartNameColumn,130);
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
        productSearchGeneration++;pendingSearchSelection=-1;
        if(productSearchTask!=null) productSearchTask.cancel();
        availableProductsTable.setItems(FXCollections.observableArrayList());
        productSearchPlaceholder.setText("Buscando productos…");entryAmountField.clear();
        productSearchDelay.playFromStart();
    }

    private void chooseSearchResult() {
        if(saving || approvedReview!=null) return;
        setKeyboardHelpVisible(false);
        productSearchDelay.stop();
        if(loadedSearchGeneration==productSearchGeneration && productSearchTask==null) {
            focusSearchResults();return;
        }
        pendingSearchSelection=productSearchGeneration;
        if(productSearchTask==null || productSearchTask.isCancelled() || activeSearchGeneration!=productSearchGeneration)
            searchAvailableProducts(productSearchField.getText(),productSearchGeneration);
    }

    private void focusSearchResults() {
        if(availableProductsTable.getItems().isEmpty()) {productSearchField.requestFocus();return;}
        availableProductsTable.getSelectionModel().selectFirst();availableProductsTable.scrollTo(0);
        if(availableProductsTable.getItems().size()==1) focusSelectedQuantity();
        else availableProductsTable.requestFocus();
    }

    private void focusSelectedQuantity() {
        if(availableProductsTable.getSelectionModel().getSelectedItem()==null) return;
        entryAmountField.requestFocus();entryAmountField.selectAll();
    }

    private void searchAvailableProducts(String query,long requestGeneration) {
        if(productSearchTask!=null) productSearchTask.cancel();
        Task<List<Product>> task=new Task<>() {
            @Override protected List<Product> call() {return productService.searchActiveProducts(query);}
        };
        productSearchTask=task;activeSearchGeneration=requestGeneration;
        task.setOnSucceeded(event -> {
            if(productSearchTask!=task) return;
            productSearchTask=null;
            if(requestGeneration!=productSearchGeneration) return;
            loadedSearchGeneration=requestGeneration;
            productSearchPlaceholder.setText("No se encontraron productos activos.");
            availableProductsTable.setItems(FXCollections.observableArrayList(task.getValue()));
            pos.ui.TableReadability.money(availablePriceColumn,availableProductsTable.getItems(),110);
            pos.ui.TableReadability.size(availableProductsTable,availableNameColumn,145);
            boolean choose=pendingSearchSelection==requestGeneration;
            pendingSearchSelection=-1;
            if(choose && productSearchField.getScene()!=null && productSearchField.isFocused()) focusSearchResults();
        });
        task.setOnFailed(event -> {
            if(productSearchTask!=task) return;
            productSearchTask=null;
            if(requestGeneration!=productSearchGeneration) return;
            pendingSearchSelection=-1;
            productSearchPlaceholder.setText("No se pudo buscar. Pulsa Enter para reintentar.");

        });
        Thread searchThread=new Thread(task,"pos-product-search");searchThread.setDaemon(true);searchThread.start();
    }

    private void selectAvailableProduct(Product product) {
        selectedProductLabel.setText(product==null?"":product.name());
        selectedProductLabel.setVisible(product!=null);selectedProductLabel.setManaged(product!=null);
        if (product == null) {
            entryAmountLabel.setText("Cantidad *");
            entryAmountField.setPromptText("Ej. 1");
            return;
        }
        boolean byUnit = product.saleUnit() == SaleUnit.UNIT;
        entryAmountLabel.setText(byUnit ? "Cantidad *" : "Peso en gramos *");
        entryAmountField.setPromptText(byUnit ? "Ej. 1" : "Ej. 250");
        entryAmountField.setText(byUnit ? "1" : "");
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

    private CartLine checkedCartLine(Product product,int amount,CartLine replacing) {
        CartLine candidate=createCartLine(product,amount);
        long total=candidate.subtotal();
        for(var line:cartLines) if(line!=replacing) total=Math.addExact(total,line.subtotal());
        return candidate;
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
        pos.ui.TableReadability.money(cartSubtotalColumn,cartLines,100);
        pos.ui.TableReadability.size(cartTable,cartNameColumn,130);
        long total = cartTotal();
        totalLabel.setText(formatMoney(total));
        updateStockWarning(cartLines.stream().map(CartLine::product).toList());
        cartCountLabel.setText(cartLines.size() + (cartLines.size()==1?" línea":" líneas"));
        updatePaymentSummary();
    }

    private void updateStockWarning(List<Product> products) {
        var details=cartLines.stream().map(line -> line.product().saleUnit()==SaleUnit.UNIT
                ? new SaleDetail(line.product().id(),line.amount(),null):new SaleDetail(line.product().id(),null,line.amount())).toList();
        var shortages=pos.service.StockService.shortages(details,products);
        String warning=shortages.isEmpty()?"":"Stock insuficiente: "+shortages.size()+ (shortages.size()==1?" producto.":" productos.");
        stockWarningLabel.setText(warning);stockWarningLabel.setVisible(!warning.isEmpty());stockWarningLabel.setManaged(!warning.isEmpty());
    }

    private void updatePaymentControls() {
        updatePaymentSummary();
    }

    private void updatePaymentSummary() {
        invalidateCheckoutReview();clearCheckoutHint();
        long total=cartTotal(),firstAmount=total;
        boolean split=splitPaymentCheckBox.isSelected();
        String summary="";
        if(split && total>0) {
            Long second=parseOptionalLong(secondaryAmountField.getText());
            firstAmount=second==null?total:total-second;
            if(primaryPaymentMethod.getValue()==null || secondaryPaymentMethod.getValue()==null) summary="Selecciona ambos medios.";
            else if(primaryPaymentMethod.getValue()==secondaryPaymentMethod.getValue()) summary="Elige dos medios distintos.";
            else if(second==null || second<=0 || second>=total) summary="Completa el segundo importe.";
            else summary="Primer pago: "+formatMoney(firstAmount);
        }
        primaryPaymentSummary.setText(summary);primaryPaymentSummary.setVisible(!summary.isEmpty());primaryPaymentSummary.setManaged(!summary.isEmpty());
        updateChangeDisplay(total,firstAmount);updateCheckoutReadiness();
    }

    private void updateChangeDisplay(long total,long primaryApplied) {
        boolean split=splitPaymentCheckBox.isSelected();
        boolean primaryCash=primaryPaymentMethod.getValue()==PaymentMethod.CASH;
        boolean secondaryCash=split && secondaryPaymentMethod.getValue()==PaymentMethod.CASH;
        boolean visible=total>0 && (primaryCash || secondaryCash);
        changeBox.setVisible(visible);changeBox.setManaged(visible);
        if(!visible) return;
        changeBox.getStyleClass().removeAll("change-ready","change-shortfall");
        Long secondaryApplied=split?parseOptionalLong(secondaryAmountField.getText()):null;
        if(split && (secondaryApplied==null || secondaryApplied<=0 || secondaryApplied>=total
                || primaryPaymentMethod.getValue()==null || secondaryPaymentMethod.getValue()==null
                || primaryPaymentMethod.getValue()==secondaryPaymentMethod.getValue())) {
            changeBox.setVisible(false);changeBox.setManaged(false);
            setChangeText("Revisa el pago dividido","—","Elige dos medios distintos e indica cuánto cubre el segundo.");return;
        }
        long applied=primaryCash?primaryApplied:secondaryApplied;
        Long received=parseOptionalLong(primaryCash?primaryTenderedField.getText():secondaryTenderedField.getText());
        if(received==null) {
            changeBox.setVisible(false);changeBox.setManaged(false);
            setChangeText("Vuelto a entregar","—","Ingresa el efectivo recibido para calcularlo.");return;
        }
        if(received<applied) {
            changeBox.getStyleClass().add("change-shortfall");
            setChangeText("Falta recibir",formatMoney(applied-received),"El efectivo recibido todavía no cubre su parte del cobro.");
        } else {
            changeBox.getStyleClass().add("change-ready");
            setChangeText("Vuelto a entregar",formatMoney(received-applied),received==applied?"Importe exacto: no hay vuelto.":"Efectivo recibido: "+formatMoney(received)+".");
        }
    }

    private void setChangeText(String caption,String amount,String help) {
        changeCaption.setText(caption);changeAmountLabel.setText(amount);
        changeBox.setAccessibleText(caption+": "+amount+". "+help);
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

    @Override public boolean hasPendingWork() { return !cartLines.isEmpty(); }

    @Override public void onShown() {
        invalidateCheckoutReview();updateCheckoutReadiness();enterHeld=false;
        try { categories = categoryService.findAllCategories(); scheduleProductSearch(); updateStockWarning(productService.findProducts("",true)); }
        catch (RepositoryException exception) { showFeedback(exception.getMessage(), true); }
    }

    private void resetSale() {
        setKeyboardHelpVisible(false);
        showFeedback("",false);showEntryProblem("");
        invalidateCheckoutReview();
        checkoutHintLabel.setText("");checkoutHintLabel.setVisible(false);checkoutHintLabel.setManaged(false);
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
        boolean visible=error && message!=null && !message.isBlank();
        feedbackLabel.setText(visible?message:"");feedbackLabel.setVisible(visible);feedbackLabel.setManaged(visible);
        feedbackLabel.getStyleClass().removeAll("feedback-error","feedback-success");
        if(visible) feedbackLabel.getStyleClass().add("feedback-error");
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
    @FXML private void openBackups() throws IOException {App.showBackups();}

}
