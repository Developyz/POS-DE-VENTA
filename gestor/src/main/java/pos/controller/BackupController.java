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
    @FXML private Button createButton,chooseButton,restoreButton,backButton;
    @FXML private Label createStatus,restoreStatus,restoreSummary;
    @FXML private VBox restoreDetails;
    @FXML private ProgressIndicator progress;
    public BackupController() {this(new BackupService());}
    public BackupController(BackupService service) {this(service,Platform::exit);}
    public BackupController(BackupService service,Runnable closeApplication) {this.service=service;this.closeApplication=closeApplication;}
    @Override public boolean isBusy() {return busy;}
    @Override public boolean canLeave() {return !busy;}
    @FXML private void initialize() {setBusy(false);}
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
        if(App.hasPendingChanges()) {restoreStatus.setText("Hay cambios pendientes. La restauración no se preparó.");return;}
        BackupInfo approved=selected;restoreStatus.setText("");
        run(() -> service.prepareRestore(approved),info -> closeApplication.run(),restoreStatus);
    }
    private <T> void run(Supplier<T> operation,Consumer<T> success,Label error) {
        setBusy(true);
        var task=new Task<T>() {protected T call(){return operation.get();}};
        task.setOnSucceeded(event -> {setBusy(false);success.accept(task.getValue());restoreButton.setDisable(selected==null);});
        task.setOnFailed(event -> {setBusy(false);status(error,task.getException().getMessage()==null?"No se pudo completar la operación.":task.getException().getMessage(),true);});
        var worker=new Thread(task,"pos-backup");worker.setDaemon(true);worker.start();
    }
    private static String count(long value,String singular,String plural) {return value+" "+(value==1?singular:plural);}
    private static void status(Label label,String message,boolean error) {
        label.getStyleClass().removeAll("feedback-error","feedback-success");
        label.getStyleClass().add(error?"feedback-error":"feedback-success");label.setText(message);
    }
    private void setBusy(boolean value) {
        busy=value;createButton.setDisable(value);chooseButton.setDisable(value);restoreButton.setDisable(value||selected==null);backButton.setDisable(value);
        progress.setVisible(value);progress.setManaged(value);
    }
}
