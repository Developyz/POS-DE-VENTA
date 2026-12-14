package pos.controller;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import pos.service.Services;
import pos.App;
import pos.model.PaymentMethod;
import pos.model.Refund;
import pos.model.RefundDetail;
import pos.model.RefundHistory;
import pos.model.SaleHistory;
import pos.model.SaleLineHistory;
import pos.model.SalePaymentHistory;
import pos.model.SaleSummary;
import pos.model.SaleUnit;
import pos.repository.RepositoryException;
import pos.service.RefundService;
import pos.service.SaleHistoryService;
import pos.service.ValidationException;

public class SaleHistoryController implements pos.ui.WorkspaceScreen {
    private boolean restoringSelection;
    private boolean restoringRefundLineSelection;
    private SaleLineHistory refundEditorLine;
    private String refundQuantityBaseline = "";

    private static String normalizedQuantity(String value) {
        return (value == null ? "" : value.trim()).replaceFirst("^0+(?!$)", "");
    }

    private boolean hasUnaddedLineChanges() {
        return refundEditorLine != null &&
                (!normalizedQuantity(refundQuantityField.getText()).equals(normalizedQuantity(refundQuantityBaseline))
                        || restockCheckBox.isSelected());
    }
    @FXML private javafx.scene.control.CheckBox restockCheckBox;
    @FXML private TableColumn<PendingRefundLine,String> pendingStockColumn;

    @Override public boolean hasPendingWork() {
        return !pendingRefundLines.isEmpty() || !refundReasonField.getText().isBlank()
                || !transferReferenceField.getText().isBlank() || hasUnaddedLineChanges();
    }

    private boolean discardRefund() {
        if (!hasPendingWork()) { return true; }
        if (!pos.ui.Confirmations.discard(salesTable.getScene().getWindow(),
                "Al cambiar de venta o búsqueda perderás la devolución que no guardaste.")) { return false; }
        pendingRefundLines.clear(); refundReasonField.clear(); transferReferenceField.clear();
        renderRefundLine(null);
        return true;
    }

    @Override public void onShown() {
        if (!hasPendingWork()) { loadSales(selectedHistory == null ? 0 : selectedHistory.summary().id()); }
    }

    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-PY"));
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SaleHistoryService saleHistoryService =
            Services.saleHistory();
    private final RefundService refundService =
            Services.refunds();
    private final ObservableList<PendingRefundLine> pendingRefundLines =
            FXCollections.observableArrayList();

    private SaleHistory selectedHistory;

    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private TextField ticketSearchField;
    @FXML
    private TableView<SaleSummary> salesTable;
    @FXML
    private TableColumn<SaleSummary, String> ticketColumn;
    @FXML
    private TableColumn<SaleSummary, String> saleDateColumn;
    @FXML
    private TableColumn<SaleSummary, String> saleTotalColumn;
    @FXML
    private TableColumn<SaleSummary, String> saleNetColumn;
    @FXML
    private Label selectedSaleLabel;
    @FXML
    private Label totalAmountLabel;
    @FXML
    private Label refundedAmountLabel;
    @FXML
    private Label netAmountLabel;
    @FXML
    private Label paymentSummaryLabel;
    @FXML
    private TableView<SaleLineHistory> saleLinesTable;
    @FXML
    private TableColumn<SaleLineHistory, String> lineProductColumn;
    @FXML
    private TableColumn<SaleLineHistory, String> lineQuantityColumn;
    @FXML
    private TableColumn<SaleLineHistory, String> lineReturnedColumn;
    @FXML
    private TableColumn<SaleLineHistory, String> linePriceColumn;
    @FXML
    private TableColumn<SaleLineHistory, String> lineTotalColumn;
    @FXML
    private TableView<RefundHistory> refundsTable;
    @FXML
    private TableColumn<RefundHistory, String> refundDateColumn;
    @FXML
    private TableColumn<RefundHistory, String> refundDetailsColumn;
    @FXML
    private TableColumn<RefundHistory, String> refundReasonColumn;
    @FXML
    private TableColumn<RefundHistory, String> refundPaymentColumn;
    @FXML
    private TableColumn<RefundHistory, String> refundAmountColumn;
    @FXML
    private Label refundQuantityLabel;
    @FXML
    private TextField refundQuantityField;
    @FXML
    private TextField refundReasonField;
    @FXML
    private ComboBox<PaymentMethod> refundPaymentComboBox;
    @FXML
    private TextField transferReferenceField;
    @FXML
    private TableView<PendingRefundLine> pendingRefundTable;
    @FXML
    private TableColumn<PendingRefundLine, String> pendingProductColumn;
    @FXML
    private TableColumn<PendingRefundLine, String> pendingQuantityColumn;
    @FXML
    private TableColumn<PendingRefundLine, String> pendingAmountColumn;
    @FXML
    private Label refundTotalLabel;
    @FXML
    private Label feedbackLabel;
    @FXML
    private Button addRefundLineButton;
    @FXML
    private Button removeRefundLineButton;
    @FXML
    private Button saveRefundButton;

    @FXML
    public void initialize() {
        pos.ui.TableReadability.flexible(salesTable,ticketColumn,95);
        pos.ui.TableReadability.flexible(saleLinesTable,lineProductColumn,150);
        refundsTable.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        pendingRefundTable.setColumnResizePolicy(javafx.scene.control.TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        configureTables();
        refundQuantityField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));
        refundPaymentComboBox.setItems(FXCollections.observableArrayList(
                PaymentMethod.CASH,
                PaymentMethod.TRANSFER));
        refundPaymentComboBox.setCellFactory(list -> new PaymentMethodCell());
        refundPaymentComboBox.setButtonCell(new PaymentMethodCell());
        refundPaymentComboBox.getSelectionModel().select(PaymentMethod.CASH);
        pendingRefundTable.setItems(pendingRefundLines);

        salesTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, sale) -> showSale(sale));
        saleLinesTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, line) -> selectLine(line));
        pendingRefundTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, line) ->
                        removeRefundLineButton.setDisable(line == null));
        refundPaymentComboBox.valueProperty().addListener(
                (observable, previous, method) ->
                        transferReferenceField.setDisable(method != PaymentMethod.TRANSFER));

        loadSales(0);
        transferReferenceField.setDisable(true);
        updatePendingRefundTotal();
    }

    @FXML
    private void searchSales() {
        loadSales(0);
    }

    @FXML
    private void clearSearch() {
        if (!discardRefund()) { return; }
        ticketSearchField.clear();
        fromDatePicker.setValue(null);
        toDatePicker.setValue(null);
        loadSales(0);
    }

    @FXML
    private void addRefundLine() {
        if (restoringRefundLineSelection) { return; }
        SaleLineHistory line = refundEditorLine;
        if (selectedHistory == null || line == null) {
            showFeedback("Selecciona una línea de venta.", true);
            return;
        }

        try {
            int amount;
            try {
                amount = Integer.parseInt(refundQuantityField.getText().trim());
            } catch (NumberFormatException exception) {
                throw new ValidationException("Ingresa una cantidad o peso válido.");
            }
            if (amount <= 0) {
                throw new ValidationException("La cantidad o el peso debe ser mayor que cero.");
            }
            if (pendingRefundLines.stream().anyMatch(
                    pending -> pending.detail().saleDetailId() == line.id())) {
                throw new ValidationException(
                        "Esa línea ya está agregada a esta devolución.");
            }

            RefundDetail detail = line.saleUnit() == SaleUnit.UNIT
                    ? new RefundDetail(line.id(), amount, null, restockCheckBox.isSelected())
                    : new RefundDetail(line.id(), null, amount, restockCheckBox.isSelected());
            int remaining = line.saleUnit() == SaleUnit.UNIT
                    ? line.quantity() - line.returnedQuantity()
                    : line.grams() - line.returnedGrams();
            if (amount > remaining) {
                throw new ValidationException(
                        "La cantidad supera lo pendiente de devolver ("
                                + remaining + ").");
            }

            List<RefundDetail> requestedDetails = new ArrayList<>();
            pendingRefundLines.forEach(item -> requestedDetails.add(item.detail()));
            requestedDetails.add(detail);
            long total = refundService.estimateRefundTotal(
                    selectedHistory.summary().id(),
                    requestedDetails);
            long lineTotal = refundService.estimateRefundTotal(
                    selectedHistory.summary().id(),
                    List.of(detail));
            pendingRefundLines.add(new PendingRefundLine(line, detail, lineTotal));
            restockCheckBox.setSelected(false);
            refundTotalLabel.setText(formatMoney(total));
            saveRefundButton.setDisable(false);
            refundQuantityField.clear();
            refundQuantityBaseline = "";
            restockCheckBox.setSelected(false);
            showFeedback("", false);
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void removeRefundLine() {
        PendingRefundLine selected =
                pendingRefundTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            pendingRefundLines.remove(selected);
            updatePendingRefundTotal();
        }
    }

    @FXML
    private void saveRefund() {
        if (restoringRefundLineSelection) { return; }
        if (selectedHistory == null || pendingRefundLines.isEmpty()) {
            showFeedback("Agrega al menos un producto a devolver.", true);
            return;
        }
        String reason = refundReasonField.getText() == null
                ? ""
                : refundReasonField.getText().trim();
        if (reason.isEmpty()) {
            showFeedback("El motivo de devolución es obligatorio.", true);
            return;
        }
        PaymentMethod method = refundPaymentComboBox.getValue();
        if (method == null) {
            showFeedback("Selecciona el medio del reembolso.", true);
            return;
        }

        if (hasUnaddedLineChanges()) {
            if (!pos.ui.Confirmations.discard(salesTable.getScene().getWindow(),
                    "Se perderán los cambios sin agregar de este producto. Los productos ya agregados se conservarán.")) { return; }
            renderRefundLine(refundEditorLine);
        }

        long amount = pendingRefundLines.stream()
                .mapToLong(PendingRefundLine::refundAmount)
                .sum();
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Se registrará un reembolso de " + formatMoney(amount)
                        + ". Confirma que ya entregaste el efectivo o verificaste "
                        + "la transferencia.",
                ButtonType.CANCEL,
                ButtonType.OK);
        confirmation.setTitle("Confirmar devolución");
        confirmation.setHeaderText(null);
        confirmation.getDialogPane().getStyleClass().add("app-dialog-destructive");
        ((Button)confirmation.getDialogPane().lookupButton(ButtonType.OK)).setText("Registrar reembolso");
        pos.ui.AppDialogs.style(confirmation);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        if (!pos.ui.ManagerAuthorization.authorize(salesTable.getScene().getWindow(),
                "Autoriza el reembolso de " + formatMoney(amount))) {
            return;
        }

        long saleId = selectedHistory.summary().id();
        try {
            List<RefundDetail> details = pendingRefundLines.stream()
                    .map(PendingRefundLine::detail)
                    .toList();
            String reference = method == PaymentMethod.TRANSFER
                    && transferReferenceField.getText() != null
                            ? transferReferenceField.getText().trim()
                            : null;
            refundService.createRefund(new Refund(
                    saleId,
                    reason,
                    method,
                    reference == null || reference.isEmpty() ? null : reference,
                    details));
            pendingRefundLines.clear();
            refundReasonField.clear();
            transferReferenceField.clear();
            loadSales(saleId);
            showFeedback("Devolución registrada correctamente.", false);
        } catch (ValidationException | RepositoryException exception) {
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void previewTicket() {
        SaleSummary sale = salesTable.getSelectionModel().getSelectedItem();
        if (sale == null) {
            showFeedback("Selecciona una venta para ver su ticket.", true);
            return;
        }
        try {
            App.showTicketPreview(sale.id());
        } catch (IOException exception) {
            showFeedback("No se pudo abrir la vista previa del ticket.", true);
        }
    }

    @FXML
    private void openDashboard() throws IOException {
        App.setRoot("primary");
    }

    @FXML
    private void openNewSale() throws IOException {
        App.setRoot("new-sale");
    }

    @FXML
    private void openProducts() throws IOException {
        App.setRoot("products");
    }

    @FXML
    private void openCategories() throws IOException {
        App.setRoot("categories");
    }

    private void configureTables() {
        ticketColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().ticketNumber()+"\n"+cell.getValue().soldAt().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy"))));
        pos.ui.TableReadability.wrap(ticketColumn);
        saleDateColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().soldAt().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy"))));
        saleTotalColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().totalAmount())));
        saleNetColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().netAmount())));

        lineProductColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().productName() + "\nVendido: " + formatQuantity(cell.getValue())
                        + " · " + formatUnitPrice(cell.getValue())
                        + "\nDevuelto: " + formatReturned(cell.getValue())));
        pos.ui.TableReadability.wrap(lineProductColumn);
        lineQuantityColumn.setVisible(false);
        lineReturnedColumn.setVisible(false);
        linePriceColumn.setVisible(false);
        lineQuantityColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatQuantity(cell.getValue())));
        lineReturnedColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatReturned(cell.getValue())));
        linePriceColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatUnitPrice(cell.getValue())));
        lineTotalColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().lineTotal())));

        refundDateColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatDate(cell.getValue().refundedAt())));
        refundDetailsColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatRefundDetails(cell.getValue())));
        refundReasonColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().reason()));
        refundPaymentColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatRefundPayment(cell.getValue())));
        refundAmountColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().totalAmount())));

        pendingStockColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().detail().restock()?"Reingresa":"No reingresa"));
        pendingProductColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().line().productName()));
        pendingQuantityColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatRefundQuantity(cell.getValue().detail())));
        pendingAmountColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatMoney(cell.getValue().refundAmount())));
    }

    private void loadSales(long selectSaleId) {
        if (!discardRefund()) { return; }
        try {
            List<SaleSummary> sales = saleHistoryService.findSales(
                    fromDatePicker.getValue(),
                    toDatePicker.getValue(),
                    ticketSearchField.getText());
            salesTable.setItems(FXCollections.observableArrayList(sales));
            pos.ui.TableReadability.money(saleTotalColumn,sales,100);
            pos.ui.TableReadability.money(saleNetColumn,sales,100);
            pos.ui.TableReadability.size(salesTable,ticketColumn,95);
            if (selectSaleId > 0) {
                sales.stream()
                        .filter(sale -> sale.id() == selectSaleId)
                        .findFirst()
                        .ifPresent(sale -> salesTable.getSelectionModel().select(sale));
            } else if (!sales.isEmpty()) {
                salesTable.getSelectionModel().selectFirst();
            } else {
                salesTable.getSelectionModel().clearSelection();
                clearSaleDetails();
            }
            showFeedback("", false);
        } catch (ValidationException | RepositoryException exception) {
            salesTable.setItems(FXCollections.observableArrayList());
            clearSaleDetails();
            showFeedback(exception.getMessage(), true);
        }
    }

    private void showSale(SaleSummary sale) {
        if (restoringSelection) { return; }
        if (!discardRefund()) {
            var previous = selectedHistory == null ? null : selectedHistory.summary();
            javafx.application.Platform.runLater(() -> {
                restoringSelection = true;
                try { salesTable.getSelectionModel().select(previous); }
                finally { restoringSelection = false; }
            });
            return;
        }
        pendingRefundLines.clear();
        refundReasonField.clear();
        transferReferenceField.clear();
        if (sale == null) {
            clearSaleDetails();
            updatePendingRefundTotal();
            return;
        }

        try {
            selectedHistory = saleHistoryService.findSaleHistory(sale.id());
            SaleSummary summary = selectedHistory.summary();
            selectedSaleLabel.setText(
                    "Ticket " + summary.ticketNumber() + " · "
                            + formatDate(summary.soldAt()));
            totalAmountLabel.setText(formatMoney(summary.totalAmount()));
            refundedAmountLabel.setText(formatMoney(summary.refundedAmount()));
            netAmountLabel.setText(formatMoney(summary.netAmount()));
            saleLinesTable.setItems(FXCollections.observableArrayList(selectedHistory.lines()));
            pos.ui.TableReadability.money(lineTotalColumn,selectedHistory.lines(),100);
            pos.ui.TableReadability.size(saleLinesTable,lineProductColumn,150);
            refundsTable.setItems(FXCollections.observableArrayList(selectedHistory.refunds()));
            paymentSummaryLabel.setText(formatPayments(selectedHistory.payments()));
            saleLinesTable.getSelectionModel().clearSelection();
            selectLine(null);
            updatePendingRefundTotal();
        } catch (RepositoryException exception) {
            clearSaleDetails();
            showFeedback(exception.getMessage(), true);
        }
    }

    private void selectLine(SaleLineHistory line) {
        if (restoringRefundLineSelection) { return; }
        if (line != null && refundEditorLine != null && line.id() == refundEditorLine.id()) { return; }
        if (hasUnaddedLineChanges() && !pos.ui.Confirmations.discard(salesTable.getScene().getWindow(),
                "Se perderán los cambios sin agregar de este producto.")) {
            var previous = refundEditorLine;
            restoringRefundLineSelection = true;
            javafx.application.Platform.runLater(() -> {
                try { saleLinesTable.getSelectionModel().select(previous); }
                finally { restoringRefundLineSelection = false; }
            });
            return;
        }
        renderRefundLine(line);
    }

    private void renderRefundLine(SaleLineHistory line) {
        boolean available = line != null && (line.saleUnit() == SaleUnit.UNIT
                ? line.returnedQuantity() < line.quantity()
                : line.returnedGrams() < line.grams());
        refundEditorLine = available ? line : null;
        addRefundLineButton.setDisable(!available);
        refundQuantityField.setDisable(!available);
        restockCheckBox.setDisable(!available);
        restockCheckBox.setSelected(false);
        if (!available) {
            refundQuantityLabel.setText("Cantidad o peso pendiente");
            refundQuantityField.clear();
            refundQuantityBaseline = "";
            restockCheckBox.setSelected(false);
            refundQuantityField.setPromptText("Selecciona una línea disponible");
            return;
        }

        if (line.saleUnit() == SaleUnit.UNIT) {
            int remaining = line.quantity() - line.returnedQuantity();
            refundQuantityLabel.setText("Cantidad a devolver (unidades)");
            refundQuantityField.setPromptText("Máximo " + remaining);
            refundQuantityField.setText(Integer.toString(remaining));
        } else {
            int remaining = line.grams() - line.returnedGrams();
            refundQuantityLabel.setText("Peso a devolver (gramos)");
            refundQuantityField.setPromptText("Máximo " + remaining);
            refundQuantityField.setText(Integer.toString(remaining));
        }
        refundQuantityBaseline = refundQuantityField.getText();
    }

    private void clearSaleDetails() {
        selectedHistory = null;
        selectedSaleLabel.setText("Selecciona una venta para consultar sus detalles.");
        totalAmountLabel.setText(formatMoney(0));
        refundedAmountLabel.setText(formatMoney(0));
        netAmountLabel.setText(formatMoney(0));
        paymentSummaryLabel.setText("Sin pagos para mostrar.");
        saleLinesTable.setItems(FXCollections.observableArrayList());
        refundsTable.setItems(FXCollections.observableArrayList());
        pendingRefundLines.clear();
        selectLine(null);
        updatePendingRefundTotal();
    }

    private void updatePendingRefundTotal() {
        List<RefundDetail> details = pendingRefundLines.stream()
                .map(PendingRefundLine::detail)
                .toList();
        long total = pendingRefundLines.stream()
                .mapToLong(PendingRefundLine::refundAmount)
                .sum();
        refundTotalLabel.setText(formatMoney(total));
        saveRefundButton.setDisable(selectedHistory == null || details.isEmpty());
        removeRefundLineButton.setDisable(
                pendingRefundTable.getSelectionModel().getSelectedItem() == null);
    }

    private String formatPayments(List<SalePaymentHistory> payments) {
        if (payments.isEmpty()) {
            return "Sin pagos registrados.";
        }
        return payments.stream()
                .map(payment -> {
                    String text = paymentName(payment.method()) + ": "
                            + formatMoney(payment.appliedAmount());
                    if (payment.tenderedAmount() != null) {
                        text += " (entregado " + formatMoney(payment.tenderedAmount()) + ")";
                    }
                    if (payment.changeAmount() != null) {
                        text += " (vuelto " + formatMoney(payment.changeAmount()) + ")";
                    }
                    return text;
                })
                .reduce((first, second) -> first + "  ·  " + second)
                .orElse("Sin pagos registrados.");
    }

    private String formatRefundDetails(RefundHistory refund) {
        return refund.details().stream()
                .map(detail -> detail.productName() + " "
                        + (detail.quantity() != null
                                ? detail.quantity() + " un."
                                : detail.grams() + " g") + (detail.restock()?" (reingreso solicitado)":" (sin reingreso)"))
                .reduce((first, second) -> first + ", " + second)
                .orElse("Sin detalle");
    }

    private String formatRefundPayment(RefundHistory refund) {
        String method = paymentName(refund.paymentMethod());
        return refund.transferReference() == null
                ? method
                : method + " · " + refund.transferReference();
    }

    private String formatQuantity(SaleLineHistory line) {
        return line.saleUnit() == SaleUnit.UNIT
                ? line.quantity() + " un."
                : line.grams() + " g";
    }

    private String formatReturned(SaleLineHistory line) {
        int returned = line.saleUnit() == SaleUnit.UNIT
                ? line.returnedQuantity()
                : line.returnedGrams();
        String unit = line.saleUnit() == SaleUnit.UNIT ? " un." : " g";
        String amount = returned + unit;
        return line.refundedAmount() > 0
                ? amount + " · " + formatMoney(line.refundedAmount())
                : amount;
    }

    private String formatUnitPrice(SaleLineHistory line) {
        long price = line.saleUnit() == SaleUnit.UNIT
                ? line.appliedUnitPrice()
                : line.appliedPricePerKg();
        return formatMoney(price) + (line.saleUnit() == SaleUnit.UNIT ? " / un." : " / kg");
    }

    private String formatRefundQuantity(RefundDetail detail) {
        return detail.quantity() != null
                ? detail.quantity() + " un."
                : detail.grams() + " g";
    }

    private String formatMoney(long amount) {
        return CURRENCY_FORMAT.format(amount) + " ₲";
    }

    private String formatDate(java.time.LocalDateTime dateTime) {
        return DATE_FORMAT.format(dateTime);
    }

    private String paymentName(PaymentMethod method) {
        return switch (method) {
            case CASH -> "Efectivo";
            case CARD -> "Tarjeta";
            case TRANSFER -> "Transferencia";
        };
    }

    private void showFeedback(String message, boolean error) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-error", "feedback-success");
        if (message != null && !message.isBlank()) {
            feedbackLabel.getStyleClass().add(error ? "feedback-error" : "feedback-success");
        }
    }

    private record PendingRefundLine(
            SaleLineHistory line,
            RefundDetail detail,
            long refundAmount) {
    }

    private static final class PaymentMethodCell extends ListCell<PaymentMethod> {
        @Override
        protected void updateItem(PaymentMethod method, boolean empty) {
            super.updateItem(method, empty);
            if (empty || method == null) {
                setText(null);
            } else {
                setText(method == PaymentMethod.CASH ? "Efectivo" : "Transferencia");
            }
        }
    }
    @FXML private void openBackups() throws IOException {App.showBackups();}

}
