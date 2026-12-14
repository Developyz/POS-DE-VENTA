package pos.controller;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pos.App;
import pos.model.BackupInfo;
import pos.service.BackupService;
import pos.ui.ManagerAuthorization;
import pos.ui.WorkspaceScreen;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.function.*;

public final class BackupController implements WorkspaceScreen {
    private final BackupService service;
    private final Runnable closeApplication;
    private BackupInfo selected;
    private boolean busy;
    @FXML private Button createButton,chooseButton,restoreButton,backButton,pinButton;
    @FXML private Label createStatus,restoreStatus,restoreSummary,pinStatus,pinFeedback;
    @FXML private VBox restoreDetails;
    @FXML private ProgressIndicator progress;
    public BackupController() {this(new BackupService());}
    public BackupController(BackupService service) {this(service,Platform::exit);}
    public BackupController(BackupService service,Runnable closeApplication) {this.service=service;this.closeApplication=closeApplication;}
    @Override public boolean isBusy() {return busy;}
    @Override public boolean canLeave() {return !busy;}
    @FXML private void initialize() {setBusy(false);refreshPin();}
    @Override public void onShown() {refreshPin();}
    private void refreshPin() {
        try {
            boolean configured=ManagerAuthorization.service().isConfigured();
            pinStatus.setText(configured?"Activo: se pide para reembolsos, cambios de precio, stock y restauración.":"Sin PIN: cualquiera puede hacer reembolsos y cambiar precios o stock.");
            pinButton.setText(configured?"Cambiar o quitar PIN…":"Configurar PIN…");
        } catch(RuntimeException e) {pinStatus.setText("No se pudo leer el estado del PIN.");}
    }
    @FXML private void configurePin() {
        if(busy) return;
        var service=ManagerAuthorization.service();
        boolean configured;
        try {configured=service.isConfigured();} catch(RuntimeException e) {status(pinFeedback,"No se pudo leer el estado del PIN.",true);return;}
        var current=ManagerAuthorization.pinField();var fresh=ManagerAuthorization.pinField();var repeat=ManagerAuthorization.pinField();
        var error=new Label();error.getStyleClass().add("feedback-error");error.setWrapText(true);error.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        var content=new VBox(8);
        if(configured) content.getChildren().addAll(fieldLabel("PIN actual",current),current);
        content.getChildren().addAll(fieldLabel(configured?"PIN nuevo (vacío para quitarlo)":"PIN nuevo (4 a 8 números)",fresh),fresh,fieldLabel("Repite el PIN nuevo",repeat),repeat,error);
        var accept=new ButtonType("Guardar PIN",ButtonBar.ButtonData.OK_DONE);
        var cancel=new ButtonType("Cancelar",ButtonBar.ButtonData.CANCEL_CLOSE);
        var dialog=new Alert(Alert.AlertType.NONE,null,cancel,accept);
        dialog.initOwner(App.window());dialog.setTitle("PIN de encargado");dialog.setHeaderText(configured?"Cambiar o quitar el PIN":"Configurar el PIN");
        dialog.getDialogPane().setContent(content);
        pos.ui.AppDialogs.style(dialog);
        var save=(Button)dialog.getDialogPane().lookupButton(accept);save.setDefaultButton(true);
        save.addEventFilter(javafx.event.ActionEvent.ACTION,event -> {
            try {service.change(current.getText(),fresh.getText(),repeat.getText());}
            catch(pos.service.ValidationException|pos.repository.RepositoryException e) {error.setText(e.getMessage());event.consume();}
        });
        dialog.setOnShown(event -> (configured?current:fresh).requestFocus());
        if(dialog.showAndWait().orElse(cancel)!=accept) return;
        refreshPin();
        status(pinFeedback,fresh.getText().isBlank()?"PIN quitado.":"PIN guardado.",false);
    }
    private static Label fieldLabel(String text,javafx.scene.Node field) {
        var label=new Label(text);label.getStyleClass().add("field-label");label.setLabelFor(field);return label;
    }
    @FXML private void back() {if(!busy) try {App.returnFromBackups();}catch(Exception e){status(createStatus,"No se pudo volver a la pantalla anterior.",true);}}
    private FileChooser chooser(String title) {
        var chooser=new FileChooser();chooser.setTitle(title);chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Respaldo del POS (*.db)","*.db"));return chooser;
    }
    @FXML private void createBackup() {
        if(busy) return;
        var chooser=chooser("Guardar respaldo");chooser.setInitialFileName("pos-respaldo-"+java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))+".db");
        var file=chooser.showSaveDialog(App.window());if(file==null) return;
        createStatus.setText("");run(() -> service.create(file.toPath()),info -> status(createStatus,"Respaldo guardado: "+info.file(),false),createStatus);
    }
    @FXML private void chooseRestore() {
        if(busy) return;
        var file=chooser("Elegir respaldo").showOpenDialog(App.window());if(file==null) return;
        inspectRestore(file.toPath());
    }
    public void inspectRestore(Path file) {
        if(busy) return;
        selected=null;restoreDetails.setVisible(false);restoreDetails.setManaged(false);restoreStatus.setText("");
        run(() -> service.inspect(file),info -> {
            selected=info;
            restoreSummary.setText(info.file().getFileName()+"\nArchivo modificado: "+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault()).format(info.modified())
                    +"\n"+count(info.products(),"producto","productos")+" · "+count(info.sales(),"venta","ventas")+" · "+count(info.refunds(),"devolución","devoluciones"));
            restoreDetails.setVisible(true);restoreDetails.setManaged(true);
        },restoreStatus);
    }
    @FXML private void restoreAndClose() {
        if(busy || selected==null) return;
        if(App.hasPendingChanges()) {restoreStatus.setText("Termina o descarta los cambios pendientes antes de restaurar.");return;}
        var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Se reemplazarán los datos actuales por "+selected.file().getFileName()+". Antes guardaremos una copia de seguridad. El sistema se cerrará; vuelve a abrirlo para aplicar la restauración.",ButtonType.CANCEL,ButtonType.OK);
        confirm.initOwner(App.window());confirm.setTitle("Restaurar respaldo");confirm.setHeaderText(null);
        confirm.getDialogPane().getStyleClass().add("app-dialog-destructive");
        ((Button)confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Restaurar y cerrar");
        pos.ui.AppDialogs.style(confirm);
        if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK) return;
        if(!pos.ui.ManagerAuthorization.authorize(App.window(),"Autoriza la restauración")) return;
        if(App.hasPendingChanges()) {restoreStatus.setText("Hay cambios pendientes. La restauración no se preparó.");return;}
        BackupInfo approved=selected;restoreStatus.setText("");
        run(() -> service.prepareRestore(approved),info -> closeApplication.run(),restoreStatus);
    }
    private <T> void run(Supplier<T> operation,Consumer<T> success,Label error) {
        setBusy(true);
        var task=new Task<T>() {protected T call(){return operation.get();}};
        task.setOnSucceeded(event -> {setBusy(false);success.accept(task.getValue());restoreButton.setDisable(selected==null);});
        task.setOnFailed(event -> {setBusy(false);pos.util.AppLog.error("Falló una operación de respaldo",task.getException());status(error,task.getException().getMessage()==null?"No se pudo completar la operación.":task.getException().getMessage(),true);});
        var worker=new Thread(task,"pos-backup");worker.setDaemon(true);worker.start();
    }
    private static String count(long value,String singular,String plural) {return value+" "+(value==1?singular:plural);}
    private static void status(Label label,String message,boolean error) {
        label.getStyleClass().removeAll("feedback-error","feedback-success");
        label.getStyleClass().add(error?"feedback-error":"feedback-success");label.setText(message);
    }
    private void setBusy(boolean value) {
        busy=value;createButton.setDisable(value);chooseButton.setDisable(value);restoreButton.setDisable(value||selected==null);backButton.setDisable(value);pinButton.setDisable(value);
        progress.setVisible(value);progress.setManaged(value);
    }
}
