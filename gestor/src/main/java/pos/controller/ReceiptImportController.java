package pos.controller;

import java.io.File;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.List;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.*;
import javafx.scene.image.*;
import javafx.stage.*;
import javafx.util.StringConverter;
import pos.model.*;
import pos.repository.CategoryRepository;
import pos.service.*;

public class ReceiptImportController implements pos.ui.WorkspaceScreen {
    private final ReceiptImportService service = new ReceiptImportService();
    private Path imagePath;
    private int rotation, importedCount;
    private byte[] displayedPng;
    private ReceiptRegion selectedRegion;
    private double dragX, dragY;
    private boolean busy;
    private final pos.ui.BackgroundOperation operation = new pos.ui.BackgroundOperation();
    private boolean cancellable;
    private ReceiptCatalogSnapshot catalogSnapshot;
    private final BooleanProperty showTicketReference = new SimpleBooleanProperty(false);
    @FXML private javafx.scene.layout.VBox editorPlaceholder, referenceBox, loadingPane;
    @FXML private javafx.scene.layout.HBox loadedActions,receiptFooter;
    @FXML private TitledPane receiptHelpPane;
    @FXML private TabPane workTabs;
    @FXML private Tab reviewTab, photoTab;
    @FXML private ScrollPane editorScroll, welcomePane;
    @FXML private Label draftCountLabel, statusCountsLabel, photoHintLabel, priceHelpLabel, loadingTitle, loadingFileLabel, loadingDetail;
    @FXML private Button welcomeChooseButton, welcomeManualButton, photoManualButton;
    @FXML private Button cancelReadingButton;
    @FXML private javafx.scene.shape.Rectangle cropRectangle;
    @FXML private Button cropButton, originalButton, zoomInButton, zoomOutButton;
    @FXML private CheckBox detectPaperCheckBox;
    @FXML private ImageView receiptImage;
    @FXML private TextArea recognizedText;
    @FXML private TableView<DraftRow> draftTable;
    @FXML private TableColumn<DraftRow, Boolean> selectedColumn;
    @FXML private Label purchaseWarningLabel;
    @FXML private TableColumn<DraftRow, String> nameColumn, quantityColumn, costColumn, totalColumn, reviewColumn;
    @FXML private javafx.scene.layout.VBox editorBox;
    @FXML private TextField nameEditor, salePriceEditor;
    @FXML private ComboBox<Category> categoryEditor;
    @FXML private ComboBox<SaleUnit> modeEditor;
    @FXML private CheckBox includeEditor;
    @FXML private TextArea sourceEditor;
    @FXML private Label editorStateLabel, purchaseQuantityLabel,purchaseCostLabel,purchaseTotalLabel;
    @FXML private Button removeButton;
    private DraftRow activeRow;
    private boolean saved;

    private String recognizedBaseline = "";
    private boolean removedRows;

    private boolean hasReceiptEdits() {
        return removedRows || !recognizedBaseline.equals(recognizedText.getText())
                || draftTable.getItems().stream().anyMatch(row -> row.dirty);
    }

    private boolean mayClose() {
        // A successful save closes from the Task callback, before busy is reset.
        return saved || (!busy && (!hasReceiptEdits()
                || pos.ui.Confirmations.discard(pos.App.window(),
                    "Las correcciones del ticket todavía no se guardaron. ¿Deseas descartarlas?")));
    }

    @Override public boolean canLeave() { return mayClose(); }
    @Override public boolean hasPendingWork() { return !saved && hasReceiptEdits(); }
    @Override public boolean isBusy() { return busy; }
    @FXML private TableColumn<DraftRow, Category> categoryColumn;
    @FXML private TableColumn<DraftRow, SaleUnit> modeColumn;
    @FXML private Button chooseButton, rotateButton, rebuildButton, addButton, saveButton;
    @FXML private Label statusLabel, fileLabel;

    @FXML public void initialize() {
        purchaseWarningLabel.visibleProperty().bind(purchaseWarningLabel.textProperty().isNotEmpty());
        purchaseWarningLabel.managedProperty().bind(purchaseWarningLabel.visibleProperty());
        statusLabel.visibleProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());
        receiptImage.setOnMousePressed(event -> {
            if (displayedPng == null || busy) { return; }
            dragX = Math.max(0, event.getX()); dragY = Math.max(0, event.getY());
            clearCrop(); cropRectangle.setVisible(true); event.consume();
        });
        receiptImage.setOnMouseDragged(event -> { updateCrop(event.getX(),event.getY()); event.consume(); });
        receiptImage.setOnMouseReleased(event -> { updateCrop(event.getX(),event.getY()); event.consume(); });
        draftTable.setEditable(true);
        draftTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        selectedColumn.setCellValueFactory(cell -> cell.getValue().selected);
        selectedColumn.setCellFactory(column -> new CheckBoxTableCell<DraftRow, Boolean>() {
            @Override public void updateItem(Boolean included, boolean empty) {
                super.updateItem(included, empty);
                if (getGraphic() instanceof CheckBox checkbox) {
                    if(!checkbox.getStyleClass().contains("receipt-include-check")) checkbox.getStyleClass().add("receipt-include-check");
                    checkbox.setAllowIndeterminate(false);
                    checkbox.setOnAction(event -> {
                        var row = getTableRow() == null ? null : getTableRow().getItem();
                        if (!busy && row != null) { draftTable.getSelectionModel().select(row); }
                    });
                }
            }
        });
        nameColumn.setCellValueFactory(cell -> javafx.beans.binding.Bindings.createStringBinding(
                () -> productDescription(cell.getValue()), cell.getValue().name,cell.getValue().shortReview,quantityColumn.visibleProperty(),reviewColumn.visibleProperty(),showTicketReference));
        quantityColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().amounts.quantity()==null ? "--" : cell.getValue().amounts.quantity().stripTrailingZeros().toPlainString()));
        costColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(money(cell.getValue().amounts.unitCost())));
        totalColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(money(cell.getValue().amounts.total())));
        reviewColumn.setCellValueFactory(cell -> cell.getValue().shortReview);
        quantityColumn.visibleProperty().bind(draftTable.widthProperty().greaterThanOrEqualTo(680).and(showTicketReference));
        costColumn.visibleProperty().bind(showTicketReference);
        totalColumn.visibleProperty().bind(showTicketReference);
        reviewColumn.visibleProperty().bind(draftTable.widthProperty().greaterThanOrEqualTo(680).or(showTicketReference.not()));
        for (var column : List.of(nameColumn,quantityColumn,costColumn,totalColumn,reviewColumn)) {
            column.setEditable(false);
            column.setCellFactory(value -> new TableCell<>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item,empty);setText(empty ? null : item);
                    var tip = empty || item == null ? null : new Tooltip(item);
                    setTooltip(tip);
                    if (column == reviewColumn) {
                        setOnMouseEntered(event -> {
                            var row = getTableRow() == null ? null : getTableRow().getItem();
                            if (tip != null && row != null) { tip.setText(row.review.get()); }
                        });
                    }
                }
            });
        }
        pos.ui.TableReadability.wrap(nameColumn);
        pos.ui.TableReadability.flexible(draftTable,nameColumn,120);
        draftTable.setRowFactory(table -> new TableRow<>() {
            private javafx.beans.binding.BooleanBinding invalid;
            private final javafx.beans.InvalidationListener changed = value -> refreshState();
            private void refreshState() {
                pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("receipt-error"), invalid != null && invalid.get());
            }
            @Override protected void updateItem(DraftRow row, boolean empty) {
                if (invalid != null) { invalid.removeListener(changed); invalid.dispose(); invalid = null; }
                super.updateItem(row, empty);
                if (!empty && row != null) { invalid = row.selected.and(row.validation.isNotEmpty()); invalid.addListener(changed); }
                refreshState();
            }
        });
        catalogSnapshot = service.catalogSnapshot();
        categoryEditor.setItems(FXCollections.observableArrayList(catalogSnapshot.categories().stream().filter(Category::active).toList()));
        categoryEditor.setConverter(new StringConverter<>() {
            @Override public String toString(Category value) {return value==null ? "" : value.name();}
            @Override public Category fromString(String value) {return null;}
        });
        modeEditor.setItems(FXCollections.observableArrayList(SaleUnit.values()));
        modeEditor.setConverter(new StringConverter<>() {
            @Override public String toString(SaleUnit value) {return value==null ? "" : value==SaleUnit.UNIT ? "Por unidad" : "Por peso (precio/kg)";}
            @Override public SaleUnit fromString(String value) {return null;}
        });
        salePriceEditor.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("[0-9]*") ? change : null));
        draftTable.getSelectionModel().selectedItemProperty().addListener((obs,old,row) -> bindEditor(row));
        editorBox.setDisable(true);removeButton.setDisable(true);
        cancelReadingButton.setVisible(false); cancelReadingButton.setManaged(false);
        updateWorkspace();
    }
    @Override public void onShown() {
        updateWorkspace();
        if (!busy && draftTable.getItems().isEmpty() && displayedPng == null) { welcomeChooseButton.requestFocus(); }
    }
    private void updateWorkspace() {
        boolean hasPhoto = displayedPng != null;
        boolean hasRows = !draftTable.getItems().isEmpty();
        boolean working = hasPhoto || hasRows;
        showTicketReference.set(hasPhoto || draftTable.getItems().stream().anyMatch(row -> !row.manual));
        sizePurchaseColumns();
        saveButton.setVisible(working && !busy); saveButton.setManaged(working && !busy);
        statusCountsLabel.setVisible(working && !busy); statusCountsLabel.setManaged(working && !busy);
        welcomePane.setVisible(!working && !busy); welcomePane.setManaged(!working && !busy);
        loadingPane.setVisible(busy); loadingPane.setManaged(busy);
        workTabs.setVisible(working && !busy); workTabs.setManaged(working && !busy);
        loadedActions.setVisible(working && !busy); loadedActions.setManaged(working && !busy);
        if (hasPhoto && !workTabs.getTabs().contains(photoTab)) { workTabs.getTabs().add(photoTab); }
        if (!hasPhoto) { workTabs.getTabs().remove(photoTab); }
        chooseButton.setText(hasPhoto ? "Cambiar foto" : "Cargar foto");
        welcomeChooseButton.setDisable(busy); welcomeManualButton.setDisable(busy); photoManualButton.setDisable(busy);
        boolean editing = activeRow != null && !busy;
        priceHelpLabel.setVisible(editing && !activeRow.manual);priceHelpLabel.setManaged(priceHelpLabel.isVisible());
        receiptHelpPane.setVisible(!busy);receiptHelpPane.setManaged(!busy);
        receiptFooter.setVisible(!busy);receiptFooter.setManaged(!busy);
        referenceBox.setVisible(editing && !activeRow.manual); referenceBox.setManaged(referenceBox.isVisible());
        editorScroll.setVisible(editing); editorScroll.setManaged(editing);
        editorPlaceholder.setVisible(!editing); editorPlaceholder.setManaged(!editing);
        draftCountLabel.setText(draftTable.getItems().size() == 1 ? "1 producto" : draftTable.getItems().size() + " productos");

    }
    private String money(Long value) {
        return value==null ? "--" : java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("es-PY")).format(value);
    }
    private void bindEditor(DraftRow row) {
        if(activeRow!=null) {
            nameEditor.textProperty().unbindBidirectional(activeRow.name);
            salePriceEditor.textProperty().unbindBidirectional(activeRow.price);
            categoryEditor.valueProperty().unbindBidirectional(activeRow.category);
            modeEditor.valueProperty().unbindBidirectional(activeRow.mode);
            includeEditor.selectedProperty().unbindBidirectional(activeRow.selected);
        }
        activeRow=row;
        if(row==null) {
            nameEditor.clear();salePriceEditor.clear();categoryEditor.setValue(null);modeEditor.setValue(null);includeEditor.setSelected(false);
            sourceEditor.clear();purchaseWarningLabel.setText("");purchaseQuantityLabel.setText("—");purchaseCostLabel.setText("—");purchaseTotalLabel.setText("—");
        } else {
            nameEditor.textProperty().bindBidirectional(row.name);
            salePriceEditor.textProperty().bindBidirectional(row.price);
            categoryEditor.valueProperty().bindBidirectional(row.category);
            modeEditor.valueProperty().bindBidirectional(row.mode);
            includeEditor.selectedProperty().bindBidirectional(row.selected);
            sourceEditor.setText(row.source.get()+"\n"+row.match.get()+"\n"+row.amounts.note());
            purchaseQuantityLabel.setText(row.amounts.quantity()==null?"—":row.amounts.quantity().stripTrailingZeros().toPlainString());
            purchaseCostLabel.setText(money(row.amounts.unitCost()));purchaseTotalLabel.setText(money(row.amounts.total()));
            purchaseWarningLabel.setText(row.amounts.consistent()?"":"Importes sin verificar. Revisa la foto o corrige el texto.");
        }
        editorBox.setDisable(busy || row==null);removeButton.setDisable(busy || row==null);updateSaveButton();
    }
    private void observe(DraftRow row) {
        javafx.beans.InvalidationListener listener=value -> {row.dirty=true;updateSaveButton();};
        row.selected.addListener(listener);row.name.addListener(listener);row.price.addListener(listener);
        row.category.addListener(listener);row.mode.addListener(listener);
    }
    private boolean confirmDiscard() {
        if(!hasReceiptEdits()) {return true;}
        var alert=new Alert(Alert.AlertType.CONFIRMATION,"Releer la foto reemplazara los cambios pendientes de estas filas.",ButtonType.CANCEL,ButtonType.OK);
        alert.initOwner(pos.App.window());alert.setHeaderText("Hay productos editados sin guardar");
        alert.getDialogPane().getStyleClass().add("app-dialog-destructive");
        ((Button)alert.getDialogPane().lookupButton(ButtonType.OK)).setText("Releer y descartar cambios");
        pos.ui.AppDialogs.style(alert);
        return alert.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    @FXML private void zoomIn() { clearCrop(); receiptImage.setFitWidth(Math.min(1600, receiptImage.getFitWidth() + 100)); }
    @FXML private void zoomOut() { clearCrop(); receiptImage.setFitWidth(Math.max(190, receiptImage.getFitWidth() - 100)); }
    private void clearCrop() { selectedRegion = null; cropRectangle.setVisible(false); cropButton.setDisable(true); }
    private void updateCrop(double x, double y) {
        if (displayedPng == null || busy) { return; }
        double width = receiptImage.getBoundsInLocal().getWidth(), height = receiptImage.getBoundsInLocal().getHeight();
        x = Math.max(0,Math.min(width,x)); y = Math.max(0,Math.min(height,y));
        double left = Math.min(dragX,x), top = Math.min(dragY,y);
        double right = Math.max(dragX,x), bottom = Math.max(dragY,y);
        cropRectangle.setX(left); cropRectangle.setY(top); cropRectangle.setWidth(right-left); cropRectangle.setHeight(bottom-top);
        cropRectangle.setVisible(true);
        if (width > 0 && height > 0 && right-left>=8 && bottom-top>=8 && (right-left)/width>=0.01 && (bottom-top)/height>=0.01) {
            selectedRegion = new ReceiptRegion(left/width,top/height,right/width,bottom/height); cropButton.setDisable(false);
        } else { selectedRegion = null; cropButton.setDisable(true); }
    }
    @FXML private void cropPhoto() {
        if (selectedRegion == null || displayedPng == null || !confirmDiscard()) { return; }
        final byte[] image = displayedPng; final ReceiptRegion region = selectedRegion;
        run(new Task<ReceiptScan>() {
            @Override protected ReceiptScan call() { return new LocalReceiptOcrService().readRegion(image,region); }
        }, this::showScan, true, "Leyendo la selección", imagePath == null ? "Recorte del ticket" : imagePath.getFileName().toString());
    }
    @FXML private void originalPhoto() {
        if (imagePath != null && confirmDiscard()) { readPhoto(imagePath, rotation, false); }
    }
    @FXML private void reloadPhoto() {
        if (imagePath == null) { return; }
        boolean requested = detectPaperCheckBox.isSelected();
        detectPaperCheckBox.setSelected(loadedDetectPaper);
        if (confirmDiscard()) { readPhoto(imagePath, rotation, requested); }
    }
    private boolean loadedDetectPaper = true;
    private void showScan(ReceiptScan scan) {
        displayedPng = scan.previewPng(); clearCrop();
        receiptImage.setImage(new Image(new ByteArrayInputStream(displayedPng)));
        updateImageActions();
        recognizedText.setText(scan.text()); recognizedBaseline = scan.text(); setCandidates(scan.candidates());
        photoHintLabel.setText(scan.candidates().isEmpty() ? "No se detectaron productos. Recorta la tabla o añade una fila." : "Arrastra sobre los productos y pulsa Leer selección.");
        workTabs.getSelectionModel().select(scan.candidates().isEmpty() ? photoTab : reviewTab);
    }
    @FXML private void choosePhoto() {
        var chooser = new FileChooser(); chooser.setTitle("Elegir foto del ticket");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotos JPG y PNG", "*.jpg", "*.jpeg", "*.png"));
        File file = chooser.showOpenDialog(pos.App.window());
        if (file == null || !confirmDiscard()) { return; }
        readPhoto(file.toPath(), 0, detectPaperCheckBox.isSelected());
    }
    @FXML private void rotatePhoto() {
        if (imagePath != null && confirmDiscard()) { readPhoto(imagePath, (rotation + 1) % 4, loadedDetectPaper); }
    }
    private void readPhoto(Path path, int turns, boolean detectPaper) {
        run(new Task<ReceiptScan>() {
            @Override protected ReceiptScan call() { return new LocalReceiptOcrService().read(path, turns, detectPaper); }
        }, scan -> {
            imagePath = path; rotation = turns; loadedDetectPaper = detectPaper;
            detectPaperCheckBox.setSelected(detectPaper); fileLabel.setText(path.getFileName().toString()); showScan(scan);
        }, true, "Cargando imagen", path.getFileName().toString());
    }
    @FXML private void rebuildRows() {
        if(!confirmDiscard()) {return;}
        String text = recognizedText.getText();
        run(new Task<List<ReceiptCandidate>>() {
            @Override protected List<ReceiptCandidate> call() { return service.candidates(text); }
        }, this::setCandidates, true, "Interpretando el texto", "Creando la lista de productos para revisar");
    }
    private void setCandidates(List<ReceiptCandidate> candidates) {
        removedRows = false;
        draftTable.getSelectionModel().clearSelection();
        bindEditor(null);
        draftTable.getItems().setAll(candidates.stream().map(DraftRow::new).toList());
        for(var row:draftTable.getItems()) {observe(row);}
        draftTable.getSelectionModel().clearSelection();
        bindEditor(null);
        updateSaveButton();
        if (!candidates.isEmpty()) { workTabs.getSelectionModel().select(reviewTab); }
    }
    @FXML private void toggleInclude() { if(!includeEditor.isDisabled()) {includeEditor.setSelected(!includeEditor.isSelected());} }
    @FXML private void addRow() {
        if (busy) { return; }
        if(draftTable.getItems().size()>=500) {statusLabel.setText("Limite: 500 filas por ticket");return;}
        var row=new DraftRow(new ReceiptCandidate("Agregado manualmente","","Revisar"));row.manual=true;row.dirty=true;observe(row);
        draftTable.getItems().add(row);draftTable.getSelectionModel().select(row);draftTable.scrollTo(row);
        workTabs.getSelectionModel().select(reviewTab);
        if (imagePath == null) { fileLabel.setText("Entrada manual"); }
        javafx.application.Platform.runLater(() -> {
            if (activeRow == row && !busy) { editorScroll.applyCss(); editorScroll.layout(); nameEditor.requestFocus(); }
        });
    }
    @FXML private void removeRow() {
        if (busy) { return; }
        var row=activeRow;if(row==null) {return;}
        draftTable.getSelectionModel().clearSelection();bindEditor(null);
        draftTable.getItems().remove(row);removedRows=true;
        draftTable.getSelectionModel().clearSelection();bindEditor(null);updateSaveButton();
    }
    private List<ReceiptProductDraft> drafts() {
        return draftTable.getItems().stream().map(row -> new ReceiptProductDraft(
                row.selected.get(),row.name.get(),row.category.get()==null ? 0 : row.category.get().id(),row.mode.get(),row.price.get())).toList();
    }
    @FXML private void saveProducts() {
        if (busy) { return; }
        updateSaveButton();
        if (saveButton.isDisabled()) { focusFirstInvalid(); return; }
        var reviewed = drafts();
        run(new Task<Integer>() {
            @Override protected Integer call() { return service.saveReviewed(reviewed); }
        }, count -> { importedCount = count; saved = true; pos.App.finishProductTask(0,count + " productos creados desde el ticket. Los filtros se conservaron."); }, false);
    }
    private void focusFirstInvalid() {
        draftTable.getItems().stream().filter(row -> row.selected.get() && !row.missing().isBlank()).findFirst().ifPresent(row -> {
            draftTable.getSelectionModel().select(row); draftTable.scrollTo(row);
        });
    }
    private void applyReviews(List<ReceiptRowReview> reviews) {
        for(int index=0;index<draftTable.getItems().size();index++) {
            var row=draftTable.getItems().get(index);var review=reviews.get(index);
            row.validation.set(String.join("; ",review.errors())); row.match.set(review.catalogMatch());
            row.shortReview.set(review.valid() ? "Listo" : review.errors().stream().anyMatch(error -> error.contains("Ya existe:")) ? "Ya existe"
                    : review.errors().stream().anyMatch(error -> error.contains("Repetido entre")) ? "Repetido" : "Completar");
            if(!row.manual && !row.amounts.consistent() && !row.shortReview.get().equals("Ya existe") && !row.shortReview.get().equals("Repetido")) row.shortReview.set("Revisar importes");
            row.review.set("Fila "+review.rowNumber()+": "+(review.valid() ? "Datos completos; revisar lectura" : row.validation.get())+". "+row.amounts.note());
        }
    }
    private String productDescription(DraftRow row) {
        String name=row.name.get()==null || row.name.get().isBlank()?"Producto sin nombre":row.name.get();
        if(showTicketReference.get() && !quantityColumn.isVisible() && !row.manual) {
            name+="\nCantidad: "+(row.amounts.quantity()==null?"—":row.amounts.quantity().stripTrailingZeros().toPlainString());
        }
        if(!reviewColumn.isVisible() && (row.shortReview.get().equals("Revisar importes") || row.shortReview.get().equals("Ya existe") || row.shortReview.get().equals("Repetido"))) name+="\n"+row.shortReview.get();
        return name;
    }
    private void sizePurchaseColumns() {
        pos.ui.TableReadability.money(costColumn,draftTable.getItems(),100);
        pos.ui.TableReadability.money(totalColumn,draftTable.getItems(),110);
        pos.ui.TableReadability.size(draftTable,nameColumn,120);
    }
    private void updateSaveButton() {
        if(catalogSnapshot == null) { return; }
        applyReviews(service.review(drafts(), catalogSnapshot));
        long count=draftTable.getItems().stream().filter(row -> row.selected.get()).count();
        long invalid=draftTable.getItems().stream().filter(row -> row.selected.get() && !row.missing().isBlank()).count();
        saveButton.setText("Guardar productos"); saveButton.setDisable(busy || count==0 || invalid>0);
        String issue=activeRow==null?"":activeRow.missing();
        boolean showIssue=!issue.isBlank() && (activeRow.selected.get() || issue.contains("Ya existe:") || issue.contains("Repetido"));
        editorStateLabel.setText(showIssue?issue:"");editorStateLabel.setVisible(showIssue);editorStateLabel.setManaged(showIssue);
        if(activeRow!=null) { sourceEditor.setText(activeRow.source.get()+"\n"+activeRow.match.get()+"\n"+activeRow.amounts.note()); }
        statusCountsLabel.setText(count + " seleccionado" + (count == 1 ? "" : "s") + (invalid > 0 ? " · " + invalid + " por corregir" : ""));
        if (!busy) {
            statusLabel.setText(!draftTable.getItems().isEmpty() && count==0?"Marca los productos que guardarás.":"");
        }
        updateWorkspace();
    }
    private <T> void run(Task<T> task, java.util.function.Consumer<T> success) { run(task,success,true); }
    private <T> void run(Task<T> task, java.util.function.Consumer<T> success, boolean allowCancellation) {
        run(task, success, allowCancellation, allowCancellation ? "Leyendo el ticket" : "Guardando productos", "");
    }
    private <T> void run(Task<T> task, java.util.function.Consumer<T> success, boolean allowCancellation, String title, String context) {
        operation.start(task, allowCancellation, () -> {
            loadingTitle.setText(title); loadingFileLabel.setText(context);
            loadingFileLabel.setVisible(!context.isBlank()); loadingFileLabel.setManaged(!context.isBlank());
            loadingDetail.setText(allowCancellation ? "Puedes cancelar sin perder la revisión anterior."
                    : "No cierres el programa hasta terminar.");
            cancellable = allowCancellation; setBusy(true);
            statusLabel.setText("");
        }, outcome -> {
            cancellable = false; setBusy(false);
            if (outcome.cancelled()) {
                statusLabel.setText("Lectura cancelada. Revisión conservada; no se guardaron productos."); return;
            }
            if (outcome.error() != null) {
                if (outcome.error() instanceof ReceiptReviewException review) {
                    catalogSnapshot = review.snapshot(); updateSaveButton(); focusFirstInvalid();
                }
                statusLabel.setText(outcome.error().getMessage() == null ? "No se pudo completar la operación. Se conserva la revisión anterior." : outcome.error().getMessage()); return;
            }
            success.accept(outcome.value());
            if (!saved) { updateSaveButton(); }
        });
    }
    @FXML private void cancelReading() {
        if (!operation.cancel()) { return; }
        cancelReadingButton.setDisable(true); cancelReadingButton.setText("Cancelando…");
        loadingTitle.setText("Cancelando lectura"); loadingDetail.setText("Tus correcciones se conservarán.");
        statusLabel.setText("Cancelando. Tus correcciones se conservarán.");
    }
    private void updateImageActions() {
        boolean unavailable = busy || displayedPng == null;
        zoomInButton.setDisable(unavailable); zoomOutButton.setDisable(unavailable);
    }
    private void setBusy(boolean busy) {
        this.busy = busy;
        updateImageActions();
        pos.App.setProductTaskBusy(busy);
        cancelReadingButton.setVisible(busy && cancellable);cancelReadingButton.setManaged(busy && cancellable);
        cancelReadingButton.setDisable(!busy || !cancellable);cancelReadingButton.setText("Cancelar lectura");
        cropButton.setDisable(busy || selectedRegion == null); originalButton.setDisable(busy || imagePath == null);
        detectPaperCheckBox.setDisable(busy);
        chooseButton.setDisable(busy); rotateButton.setDisable(busy || imagePath == null);
        rebuildButton.setDisable(busy || recognizedText.getText().isBlank()); addButton.setDisable(busy);
        draftTable.setDisable(busy); recognizedText.setDisable(busy);
        editorBox.setDisable(busy || activeRow==null);removeButton.setDisable(busy || activeRow==null);
        updateSaveButton();

    }
    public int getImportedCount() { return importedCount; }
    @FXML private void close() {
        try { pos.App.setRoot("products"); }
        catch (java.io.IOException exception) { statusLabel.setText("No se pudo volver al catálogo."); }
    }

    public static class DraftRow {
        final BooleanProperty selected = new SimpleBooleanProperty(false);
        final StringProperty name, source, match;
        final StringProperty price = new SimpleStringProperty("");
        final ObjectProperty<Category> category = new SimpleObjectProperty<>();
        final ObjectProperty<SaleUnit> mode = new SimpleObjectProperty<>();
        final ReceiptAmounts amounts;
        final StringProperty validation = new SimpleStringProperty("");
        final StringProperty review = new SimpleStringProperty("");
        final StringProperty shortReview = new SimpleStringProperty("Completar");
        boolean dirty, manual;
        String missing() {
            return validation.get();
        }
        DraftRow(ReceiptCandidate candidate) {
            amounts=candidate.amounts();
            name = new SimpleStringProperty(candidate.suggestedName());
            source = new SimpleStringProperty(candidate.sourceLine()); match = new SimpleStringProperty(candidate.catalogMatch());
        }
    }
}
