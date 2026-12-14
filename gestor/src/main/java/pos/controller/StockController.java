package pos.controller;

import java.util.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pos.App;
import pos.model.*;
import pos.repository.*;
import pos.service.*;
import pos.ui.*;

public class StockController implements WorkspaceScreen {
    private final StockService service=Services.stock();
    private final ProductService products=Services.products();
    private Product product;
    private boolean saved,confirming,saving,enterHeld;
    private record ReviewedMovement(Product product,StockOperation operation,long amount,String reason,long projected) { }
    @FXML private javafx.scene.Parent stockRoot;
    @FXML private ScrollPane stockScroll;
    @FXML private Label productLabel,balanceLabel,operationHelp,amountLabel,previewLabel,feedbackLabel;
    @FXML private ComboBox<StockOperation> operationBox;
    @FXML private TextField amountField,reasonField;
    @FXML private Button saveButton;
    @FXML private TableView<StockMovement> movementTable;
    @FXML private TableColumn<StockMovement,String> dateColumn,typeColumn,deltaColumn,balanceColumn,reasonColumn;

    @FXML public void initialize() {
        amountField.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("[0-9]*")?change:null));
        operationBox.valueProperty().addListener((o,old,value) -> updatePreview());
        amountField.textProperty().addListener((o,old,value) -> updatePreview());
        reasonField.textProperty().addListener((o,old,value) -> updatePreview());
        movementTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        dateColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().occurredAt().replace('T',' ').substring(0,16)));
        typeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(typeLabel(c.getValue().type())));
        deltaColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper((c.getValue().delta()>0?"+":"")+StockAmounts.format(c.getValue().delta(),c.getValue().unit())));
        balanceColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(StockAmounts.format(c.getValue().balance(),c.getValue().unit())));
        reasonColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().reason()));
        for(var column:List.of(dateColumn,typeColumn,deltaColumn,balanceColumn,reasonColumn)) column.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String value,boolean empty) {super.updateItem(value,empty);setText(empty?null:value);setTooltip(empty||value==null?null:new Tooltip(value));}
        });
        saveButton.setDisable(true);
        saveButton.setTooltip(new Tooltip("Enter: revisar; otro Enter: guardar. Esc: volver a corregir."));
        stockRoot.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,event -> {
            if(event.getCode()!=javafx.scene.input.KeyCode.ENTER || event.isControlDown() || event.isAltDown() || event.isMetaDown()) return;
            if(event.getTarget()!=amountField && event.getTarget()!=reasonField && event.getTarget()!=saveButton) return;
            event.consume();if(enterHeld) return;enterHeld=true;save();
        });
        stockRoot.addEventFilter(javafx.scene.input.KeyEvent.KEY_RELEASED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ENTER) enterHeld=false;
        });
    }
    private static String typeLabel(String type) {
        return switch(type) {case "SALE" -> "Venta";case "REFUND" -> "Devolución de venta";default -> StockOperation.valueOf(type).toString();};
    }
    public void configure(Product selected) {
        product=products.findProducts("",true).stream().filter(p -> p.id()==selected.id()).findFirst().orElseThrow(() -> new ValidationException("El producto ya no existe"));
        productLabel.setText(product.name());balanceLabel.setText("Disponible: "+StockAmounts.format(product.stockAmount(),product.saleUnit()));
        operationBox.setItems(FXCollections.observableArrayList(product.stockAmount()==null?List.of(StockOperation.INITIAL):List.of(StockOperation.ENTRY,StockOperation.COUNT,StockOperation.LOSS,StockOperation.RETURN)));
        operationBox.getSelectionModel().selectFirst();
        movementTable.setItems(FXCollections.observableArrayList(service.history(product.id())));
        updatePreview();
    }
    private void updatePreview() {
        if(product==null) return;
        boolean reasonTooLong=reasonField.getText().strip().length()>200;
        reasonField.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"),reasonTooLong);
        reasonField.setAccessibleHelp(reasonTooLong?"El motivo admite hasta 200 caracteres.":null);
        var operation=operationBox.getValue();
        if(operation==null) {operationHelp.setText("Selecciona una operación.");saveButton.setDisable(true);previewLabel.setText("");return;}
        boolean count=operation==StockOperation.INITIAL || operation==StockOperation.COUNT;
        amountLabel.setText((count?"Cantidad física total":"Cantidad del movimiento")+(product.saleUnit()==SaleUnit.UNIT?" (unidades) *":" (gramos) *"));
        operationHelp.setText(switch(operation) {
            case INITIAL -> "Registra las existencias actuales.";
            case COUNT -> "Reemplaza el saldo con el conteo físico.";
            case ENTRY -> "Suma la cantidad recibida.";
            case LOSS -> "Descuenta la cantidad retirada.";
            case RETURN -> "Suma productos aptos. No repitas reingresos de Historial.";
        });
        saveButton.setDisable(true);previewLabel.setText("");feedbackLabel.setText("");
        try {
            long amount=StockService.parseAmount(amountField.getText(),count);
            long before=product.stockAmount()==null?0:product.stockAmount();
            long after=count?amount:operation==StockOperation.LOSS?Math.subtractExact(before,amount):Math.addExact(before,amount);
            previewLabel.setText("Saldo previsto: "+StockAmounts.format(after,product.saleUnit())+(after<0?" · Saldo negativo":""));
            if(reasonTooLong) feedbackLabel.setText("El motivo admite hasta 200 caracteres.");
            saveButton.setDisable(reasonField.getText().isBlank() || reasonTooLong || saved || confirming || saving);
        } catch(ValidationException exception) {if(!amountField.getText().isBlank()) feedbackLabel.setText(exception.getMessage());}
        catch(ArithmeticException exception) {feedbackLabel.setText("La cantidad supera el límite permitido.");}
    }
    @Override public boolean isBusy() {return confirming || saving;}
    @Override public boolean hasPendingWork() {return !saved && (!amountField.getText().isBlank() || !reasonField.getText().isBlank());}
    @Override public boolean canLeave() {return !hasPendingWork() || Confirmations.discard(App.window(),"El movimiento de stock no se guardó. Si continúas, perderás los cambios.");}
    @Override public void onShown() {amountField.requestFocus();}
    @FXML private void cancel() {
        try {App.setRoot("products");}catch(java.io.IOException exception) {feedbackLabel.setText("No se pudo volver al catálogo.");}
    }
    private ReviewedMovement reviewMovement() {
        var operation=operationBox.getValue();
        if(operation==null) {focus(operationBox);throw new ValidationException("Selecciona una operación.");}
        boolean count=operation==StockOperation.INITIAL || operation==StockOperation.COUNT;
        long amount;
        try {amount=StockService.parseAmount(amountField.getText(),count);}
        catch(ValidationException error) {focus(amountField);throw error;}
        String reason=reasonField.getText().strip();
        if(reason.isEmpty() || reason.length()>200) {focus(reasonField);throw new ValidationException("Indica un motivo de entre 1 y 200 caracteres.");}
        long before=product.stockAmount()==null?0:product.stockAmount();
        long projected=count?amount:operation==StockOperation.LOSS?Math.subtractExact(before,amount):Math.addExact(before,amount);
        return new ReviewedMovement(product,operation,amount,reason,projected);
    }
    private void focus(Control field) {ScrollFocus.focus(stockScroll,field);}
    private boolean confirmMovement(ReviewedMovement draft) {
        var accept=new ButtonType("Guardar movimiento",ButtonBar.ButtonData.OK_DONE);
        var cancel=new ButtonType("Cancelar",ButtonBar.ButtonData.CANCEL_CLOSE);
        var dialog=new Alert(Alert.AlertType.CONFIRMATION,"",cancel,accept);
        dialog.setTitle("Confirmar stock");dialog.setHeaderText("¿Guardar este movimiento de stock?");
        if(stockRoot.getScene()!=null) dialog.initOwner(stockRoot.getScene().getWindow());
        var grid=new javafx.scene.layout.GridPane();grid.setHgap(14);grid.setVgap(10);
        String[][] details={{"Producto",draft.product().name()},{"Operación",draft.operation().toString()},
                {"Cantidad",StockAmounts.format(draft.amount(),draft.product().saleUnit())},
                {"Saldo previsto",StockAmounts.format(draft.projected(),draft.product().saleUnit())+(draft.projected()<0?" · Saldo negativo":"")},
                {"Motivo",draft.reason()}};
        for(int row=0;row<details.length;row++) {
            var label=new Label(details[row][0]);label.getStyleClass().add("field-label");
            var value=new Label(details[row][1]);value.setWrapText(true);value.setMaxWidth(350);value.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);value.getStyleClass().add("body-text");
            grid.add(label,0,row);grid.add(value,1,row);javafx.scene.layout.GridPane.setHgrow(value,javafx.scene.layout.Priority.ALWAYS);
        }
        var pane=dialog.getDialogPane();pane.setContent(grid);pane.setPrefWidth(520);
        AppDialogs.style(dialog);
        var confirmButton=(Button)pane.lookupButton(accept);confirmButton.getStyleClass().add("button-primary");confirmButton.setDefaultButton(true);
        var cancelButton=(Button)pane.lookupButton(cancel);cancelButton.getStyleClass().add("button-secondary");
        dialog.setOnShown(event -> confirmButton.requestFocus());
        pane.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ESCAPE) {event.consume();cancelButton.fire();return;}
            if(event.getCode()!=javafx.scene.input.KeyCode.ENTER || event.isControlDown() || event.isAltDown() || event.isMetaDown()) return;
            event.consume();if(enterHeld) return;enterHeld=true;
            if(cancelButton.isFocused()) cancelButton.fire();else confirmButton.fire();
        });
        pane.addEventFilter(javafx.scene.input.KeyEvent.KEY_RELEASED,event -> {
            if(event.getCode()==javafx.scene.input.KeyCode.ENTER) {enterHeld=false;event.consume();}
        });
        return dialog.showAndWait().orElse(cancel)==accept;
    }
    @FXML private void save() {
        if(saved || product==null || confirming || saving) return;
        javafx.scene.Node previousFocus=stockRoot.getScene()==null?null:stockRoot.getScene().getFocusOwner();
        try {
            var draft=reviewMovement();
            boolean accepted;
            confirming=true;saveButton.setDisable(true);
            try {accepted=confirmMovement(draft);}finally {confirming=false;}
            if(!accepted) {
                updatePreview();
                if(previousFocus!=null) javafx.application.Platform.runLater(() -> {if(stockRoot.getScene()!=null && !saved) previousFocus.requestFocus();});
                return;
            }
            if(!draft.equals(reviewMovement())) {feedbackLabel.setText("Los datos cambiaron. Revisa el movimiento antes de guardar.");updateSaveAvailability();return;}
            if(!pos.ui.ManagerAuthorization.authorize(App.window(),"Autoriza el movimiento de stock")) {updatePreview();return;}
            saving=true;saveButton.setDisable(true);
            try {
                service.adjust(draft.product(),draft.operation(),draft.amount(),draft.reason());
                saved=true;App.finishProductTask(product.id(),"Stock actualizado. Movimiento registrado.");
            }finally {saving=false;}
        }catch(ValidationException|RepositoryException exception) {feedbackLabel.setText(exception.getMessage());}
        catch(ArithmeticException exception) {feedbackLabel.setText("La cantidad supera el límite permitido.");focus(amountField);}
        finally {updateSaveAvailability();}
    }
    private void updateSaveAvailability() {
        if(saved || saving || confirming) {saveButton.setDisable(true);return;}
        try {reviewMovement();saveButton.setDisable(false);}
        catch(ValidationException|ArithmeticException error) {saveButton.setDisable(true);}
    }
}
