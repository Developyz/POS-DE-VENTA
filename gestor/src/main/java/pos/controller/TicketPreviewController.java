package pos.controller;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import javafx.geometry.Pos;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pos.App;
import pos.model.AppConfig;
import pos.model.PaymentMethod;
import pos.model.SaleHistory;
import pos.model.SaleLineHistory;
import pos.model.SalePaymentHistory;
import pos.model.SaleUnit;
import pos.model.TicketData;
import pos.repository.AppConfigRepository;
import pos.repository.PrintAttemptRepository;
import pos.repository.RepositoryException;
import pos.repository.SaleHistoryRepository;
import pos.service.AppConfigService;
import pos.service.PrintService;
import pos.service.SaleHistoryService;
import pos.service.TicketService;
import pos.service.ValidationException;

public class TicketPreviewController {
    private static final NumberFormat CURRENCY_FORMAT =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-PY"));
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TicketService ticketService = new TicketService(
            new AppConfigService(new AppConfigRepository()),
            new SaleHistoryService(new SaleHistoryRepository()));
    private final PrintService printService =
            new PrintService(new PrintAttemptRepository());

    private TicketData ticketData;
    @FXML private Button returnButton;

    public void setReturnToSale(boolean fromSale) {
        returnButton.setText(fromSale ? "Nueva venta" : "Volver al historial");
    }

    @FXML
    private VBox ticketPaper;
    @FXML
    private Label storeNameLabel;
    @FXML
    private Label storeAddressLabel;
    @FXML
    private Label storePhoneLabel;
    @FXML
    private Label ticketNumberLabel;
    @FXML
    private Label ticketDateLabel;
    @FXML
    private VBox ticketLinesContainer;
    @FXML
    private Label ticketTotalLabel;
    @FXML
    private VBox ticketPaymentsContainer;
    @FXML
    private Label ticketFooterLabel;
    @FXML
    private Label feedbackLabel;
    @FXML
    private Button printButton;

    @FXML
    public void initialize() {
        printButton.setDisable(true);
        ticketPaper.sceneProperty().addListener((observable, previous, scene) -> {
            if(scene!=null) scene.getRoot().setOnKeyPressed(event -> {
                if(event.getCode()==javafx.scene.input.KeyCode.ESCAPE) {event.consume();closePreview();}
            });
        });
    }

    public void loadTicket(long saleId) {
        try {
            ticketData = ticketService.loadTicket(saleId);
            AppConfig config = ticketData.config();
            SaleHistory history = ticketData.saleHistory();

            storeNameLabel.setText(config.storeName());
            setOptionalLabel(storeAddressLabel, config.storeAddress());
            setOptionalLabel(storePhoneLabel, config.storePhone());
            ticketNumberLabel.setText(history.summary().ticketNumber());
            ticketDateLabel.setText(DATE_FORMAT.format(history.summary().soldAt()));
            ticketTotalLabel.setText(formatMoney(history.summary().totalAmount()));
            setOptionalLabel(ticketFooterLabel, config.ticketFooter());

            populateLines(history);
            populatePayments(history);
            double widthInPixels = config.paperWidthMm() * 96.0 / 25.4;
            ticketPaper.setMinWidth(widthInPixels);
            ticketPaper.setPrefWidth(widthInPixels);
            ticketPaper.setMaxWidth(widthInPixels);
            printButton.setDisable(false);
            showFeedback("Vista previa lista. Confirma la impresora al imprimir.", false);
        } catch (ValidationException | RepositoryException exception) {
            ticketData = null;
            printButton.setDisable(true);
            showFeedback(exception.getMessage(), true);
        }
    }

    @FXML
    private void printTicket() {
        if (ticketData == null) {
            showFeedback("No hay un ticket cargado para imprimir.", true);
            return;
        }

        AppConfig config = ticketData.config();
        Printer printer = findConfiguredPrinter(config.printerName()).orElse(null);
        PrinterJob job = printer == null
                ? PrinterJob.createPrinterJob()
                : PrinterJob.createPrinterJob(printer);
        if (job == null) {
            registerAttempt(
                    config.printerName(),
                    false,
                    "No se encontró una impresora disponible.");
            return;
        }

        if (!job.showPrintDialog(ticketPaper.getScene().getWindow())) {
            showFeedback("Impresión cancelada; no se registró ningún intento.", false);
            return;
        }

        String printerName = job.getPrinter() == null
                ? null
                : job.getPrinter().getName();
        if (!job.printPage(ticketPaper)) {
            job.cancelJob();
            registerAttempt(printerName, false, "La impresora rechazó el ticket.");
            return;
        }
        if (!job.endJob()) {
            registerAttempt(printerName, false, "No se pudo completar el trabajo de impresión.");
            return;
        }
        registerAttempt(printerName, true, null);
    }

    @FXML
    private void closePreview() {
        try {
            App.returnFromTicketPreview();
        } catch (IOException exception) {
            showFeedback("No se pudo volver a la pantalla anterior.", true);
        }
    }

    private Optional<Printer> findConfiguredPrinter(String printerName) {
        if (printerName == null || printerName.isBlank()) {
            return Optional.empty();
        }
        return Printer.getAllPrinters().stream()
                .filter(printer -> printer.getName().equals(printerName))
                .findFirst();
    }

    private void populateLines(SaleHistory history) {
        ticketLinesContainer.getChildren().clear();
        for (SaleLineHistory line : history.lines()) {
            VBox lineBox = new VBox(2);
            lineBox.getStyleClass().add("ticket-line");

            Label productName = new Label(line.productName());
            productName.getStyleClass().add("ticket-product-name");
            productName.setWrapText(true);

            String amountText;
            if (line.saleUnit() == SaleUnit.UNIT) {
                amountText = line.quantity()==1 ? "1 und." : line.quantity() + " × " + formatMoney(line.appliedUnitPrice());
            } else {
                amountText = line.grams() + " g × "
                        + formatMoney(line.appliedPricePerKg()) + " / kg";
            }

            HBox amountRow = new HBox(6);
            amountRow.setAlignment(Pos.CENTER_LEFT);
            Label amount = new Label(amountText);
            amount.getStyleClass().add("ticket-detail-text");
            amount.setWrapText(true);
            amount.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(amount, javafx.scene.layout.Priority.ALWAYS);
            Label subtotal = new Label(formatMoney(line.lineTotal()));
            subtotal.getStyleClass().add("ticket-detail-text");
            amountRow.getChildren().addAll(amount, subtotal);

            lineBox.getChildren().addAll(productName, amountRow);
            ticketLinesContainer.getChildren().add(lineBox);
        }
    }

    private void populatePayments(SaleHistory history) {
        ticketPaymentsContainer.getChildren().clear();
        for (SalePaymentHistory payment : history.payments()) {
            HBox paymentRow = new HBox(6);
            paymentRow.setAlignment(Pos.CENTER_LEFT);
            Label method = new Label(paymentName(payment.method()));
            method.getStyleClass().add("ticket-detail-text");
            HBox.setHgrow(method, javafx.scene.layout.Priority.ALWAYS);
            Label amount = new Label(formatMoney(payment.appliedAmount()));
            amount.getStyleClass().add("ticket-detail-text");
            paymentRow.getChildren().addAll(method, amount);
            ticketPaymentsContainer.getChildren().add(paymentRow);

            if (payment.tenderedAmount() != null) {
                addPaymentNote(
                        "Efectivo recibido",
                        formatMoney(payment.tenderedAmount()));
            }
            if (payment.changeAmount() != null) {
                addPaymentNote("Vuelto", formatMoney(payment.changeAmount()));
            }
        }
    }

    private void addPaymentNote(String label, String value) {
        HBox noteRow = new HBox(6);
        noteRow.setAlignment(Pos.CENTER_LEFT);
        Label noteLabel = new Label(label);
        noteLabel.getStyleClass().add("ticket-note-text");
        HBox.setHgrow(noteLabel, javafx.scene.layout.Priority.ALWAYS);
        Label noteValue = new Label(value);
        noteValue.getStyleClass().add("ticket-note-text");
        noteRow.getChildren().addAll(noteLabel, noteValue);
        ticketPaymentsContainer.getChildren().add(noteRow);
    }

    private void setOptionalLabel(Label label, String value) {
        boolean present = value != null && !value.isBlank();
        label.setText(present ? value.trim() : "");
        label.setVisible(present);
        label.setManaged(present);
    }

    private void registerAttempt(
            String printerName,
            boolean success,
            String errorMessage) {
        try {
            printService.recordAttempt(
                    ticketData.saleHistory().summary().id(),
                    ticketData.config(),
                    printerName,
                    success,
                    errorMessage);
            showFeedback(
                    success ? "Ticket impreso correctamente."
                            : "No se pudo imprimir: " + errorMessage,
                    !success);
        } catch (ValidationException | RepositoryException exception) {
            String message = success
                    ? "El ticket se imprimió, pero no se pudo registrar el intento: "
                            + exception.getMessage()
                    : "Falló la impresión y tampoco se pudo registrar el intento: "
                            + exception.getMessage();
            showFeedback(message, true);
        }
    }

    private String formatMoney(long amount) {
        return CURRENCY_FORMAT.format(amount) + " ₲";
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
}
