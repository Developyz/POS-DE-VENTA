package pos.controller;

import java.io.File;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import pos.App;
import pos.model.ProductImportPreview;
import pos.model.ProductImportRow;
import pos.service.ProductImportService;
import pos.service.ProductImportTemplateService;

public class ProductImportController implements pos.ui.WorkspaceScreen {
    private boolean busy;
    private final pos.ui.BackgroundOperation operation = new pos.ui.BackgroundOperation();
    private java.nio.file.Path previewPath;
    @FXML private Button reloadButton, cancelReadingButton;
    @FXML private javafx.scene.layout.HBox operationBox;
    @FXML private ProgressBar operationProgress;
    @FXML private Label operationLabel;
    private final ProductImportService service = new ProductImportService();
    private ProductImportPreview preview;
    private int importedCount;
    @FXML private TableView<ProductImportRow> previewTable;
    @FXML private TableColumn<ProductImportRow, String> rowColumn, nameColumn, categoryColumn, modeColumn, priceColumn, resultColumn;
    @FXML private Label fileLabel, summaryLabel;
    @FXML private Button chooseButton, templateButton, importButton;

    @FXML public void initialize() {
        summaryLabel.visibleProperty().bind(summaryLabel.textProperty().isNotEmpty());
        summaryLabel.managedProperty().bind(summaryLabel.visibleProperty());
        column(rowColumn, row -> Integer.toString(row.rowNumber()));
        column(nameColumn, ProductImportRow::name); column(categoryColumn, ProductImportRow::category);
        column(modeColumn, ProductImportRow::modality); column(priceColumn, ProductImportRow::price);
        column(resultColumn, row -> row.valid() ? "Listo para importar" : row.error());
        previewTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        previewTable.setRowFactory(table -> new TableRow<>() {
            @Override protected void updateItem(ProductImportRow item, boolean empty) {
                super.updateItem(item, empty);
                pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("import-error"), !empty && item != null && !item.valid());
            }
        });
    }

    private void column(TableColumn<ProductImportRow, String> column, Function<ProductImportRow, String> value) {
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setCellFactory(table -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty); setText(empty ? null : item);
                setTooltip(empty || item == null || item.isBlank() ? null : new Tooltip(item));
            }
        });
    }
    @Override public void onShown() { chooseButton.requestFocus(); }

    @FXML private void chooseFile() {
        var chooser = new FileChooser(); chooser.setTitle("Elegir Excel de productos");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx, *.xls)", "*.xlsx", "*.xls"));
        File file = chooser.showOpenDialog(previewTable.getScene().getWindow());
        if (file == null) { return; }
        readFile(file.toPath());
    }
    @FXML private void reloadFile() { if (previewPath != null && !busy) { readFile(previewPath); } }
    private void readFile(java.nio.file.Path path) {
        run(new Task<ProductImportPreview>() {
            @Override protected ProductImportPreview call() {
                updateMessage("Abriendo archivo…");
                return service.preview(path, (done, total) -> {
                    updateProgress(done, total); updateMessage("Revisando fila " + (done + 1) + " de " + (total + 1));
                });
            }
        }, result -> {
            preview = result; previewPath = path; fileLabel.setText(path.getFileName().toString());
            previewTable.setItems(FXCollections.observableArrayList(result.rows()));
            refreshControls();
            summaryLabel.setText(result.canImport()?result.rows().size()+" productos listos para importar."
                    : result.errorCount()+(result.errorCount()==1?" fila con errores.":" filas con errores.")+" Corrige el archivo y pulsa Releer.");
            previewTable.requestFocus();
        }, true);
    }
    @FXML private void saveTemplate() {
        var chooser = new FileChooser(); chooser.setTitle("Guardar plantilla de productos");
        chooser.setInitialFileName("plantilla-productos.xlsx");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        File file = chooser.showSaveDialog(previewTable.getScene().getWindow());
        if (file == null) { return; }
        var path = file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx") ? file.toPath() : java.nio.file.Path.of(file.getAbsolutePath() + ".xlsx");
        if (!path.equals(file.toPath()) && java.nio.file.Files.exists(path)
                && !pos.ui.Confirmations.confirm(App.window(), "Reemplazar plantilla", "Ya existe «" + path.getFileName() + "». ¿Deseas reemplazar ese archivo?", "Reemplazar")) { return; }
        run(new Task<Void>() {
            @Override protected Void call() throws Exception { updateMessage("Guardando plantilla…"); new ProductImportTemplateService().save(path); return null; }
        }, result -> summaryLabel.setText("Plantilla guardada."), false);
    }
    @FXML private void confirmImport() {
        if (busy || preview == null || !preview.canImport() || importedCount > 0) { return; }
        final ProductImportPreview reviewed = preview;
        run(new Task<Integer>() {
            @Override protected Integer call() { updateMessage("Guardando " + reviewed.rows().size() + " productos…"); return service.importPreview(reviewed); }
        }, count -> {
            importedCount = count; preview = null;
            summaryLabel.setText(count + " productos importados correctamente.");
            App.finishProductTask(0, count + " productos importados.");
        }, false);
    }
    private <T> void run(Task<T> task, java.util.function.Consumer<T> success, boolean cancellable) {
        operation.start(task, cancellable, () -> {
            busy = true; refreshControls(); App.setProductTaskBusy(true);
            operationBox.setVisible(true); operationBox.setManaged(true);
            operationProgress.progressProperty().bind(task.progressProperty()); operationLabel.textProperty().bind(task.messageProperty());
            cancelReadingButton.setVisible(cancellable); cancelReadingButton.setManaged(cancellable);
            cancelReadingButton.setDisable(false); cancelReadingButton.setText("Cancelar lectura");
            summaryLabel.setText(cancellable ? "" : "Guardando. No cierres esta pantalla.");
        }, outcome -> {
            busy = false; refreshControls(); App.setProductTaskBusy(false);
            operationProgress.progressProperty().unbind(); operationLabel.textProperty().unbind();
            operationBox.setVisible(false); operationBox.setManaged(false);
            if (outcome.cancelled()) { summaryLabel.setText("Lectura cancelada. Revisión conservada; no se importaron productos."); return; }
            if (outcome.error() != null) {
                summaryLabel.setText((outcome.error().getMessage() == null ? "No se pudo completar la operación." : outcome.error().getMessage())
                        + " La revisión anterior se conserva."); return;
            }
            success.accept(outcome.value());
        });
    }
    @FXML private void cancelReading() {
        if (operation.cancel()) {
            cancelReadingButton.setDisable(true); cancelReadingButton.setText("Cancelando…");
            summaryLabel.setText("Cancelando. La revisión se conservará.");
        }
    }
    private void refreshControls() {
        chooseButton.setDisable(busy); templateButton.setDisable(busy); reloadButton.setDisable(busy || previewPath == null);
        previewTable.setDisable(busy);
        importButton.setDisable(busy || preview == null || !preview.canImport() || importedCount > 0);
    }
    public int getImportedCount() { return importedCount; }
    @Override public boolean isBusy() { return busy; }
    @Override public boolean canLeave() { return !busy; }
    @FXML private void close() {
        try { App.setRoot("products"); }
        catch (java.io.IOException exception) { summaryLabel.setText("No se pudo volver al catálogo."); }
    }
}
