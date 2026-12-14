package pos;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import pos.controller.TicketPreviewController;
import pos.database.DatabaseManager;
import pos.ui.Confirmations;
import pos.ui.WorkspaceScreen;

public class App extends Application {
    private static Scene scene;
    private static String currentScreen;
    private static View productTask;
    private static javafx.scene.Node catalogContent;
    private static pos.controller.ProductWorkspaceController productWorkspace;
    private static String previewOrigin = "history";
    private static String backupOrigin="primary";
    public static boolean hasPendingChanges() {
        return productTask!=null && productTask.controller() instanceof WorkspaceScreen task && task.hasPendingWork()
                || views.values().stream().anyMatch(v -> v.controller() instanceof WorkspaceScreen screen && screen.hasPendingWork());
    }
    public static boolean hasBusyWork() {
        return productTask!=null && productTask.controller() instanceof WorkspaceScreen task && task.isBusy()
                || views.values().stream().anyMatch(v -> v.controller() instanceof WorkspaceScreen screen && screen.isBusy());
    }
    public static void showBackups() throws IOException {backupOrigin=currentScreen==null?"primary":currentScreen;setRoot("backups");}
    public static void returnFromBackups() throws IOException {setRoot(backupOrigin);}
    private static final Map<String, View> views = new LinkedHashMap<>();
    private record View(Parent root, Object controller) { }

    @Override public void start(Stage stage) throws IOException {
        pos.util.AppLog.install(DatabaseManager.dataDirectory());
        DatabaseManager.initialize();
        startDailyBackup();
        views.clear();
        productTask = null; catalogContent = null; productWorkspace = null;
        View initial = loadView("primary");
        views.put("primary", initial);
        currentScreen = "primary";
        scene = new Scene(initial.root(), 1180, 720);
        scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
        pos.ui.ScreenShortcuts.install(scene);
        stage.setTitle("demo - POS");
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            if (hasBusyWork()) {
                event.consume(); return;
            }
            boolean pending = (productTask != null && productTask.controller() instanceof WorkspaceScreen task && task.hasPendingWork())
                    || views.values().stream().anyMatch(view ->
                    view.controller() instanceof WorkspaceScreen screen && screen.hasPendingWork());
            if (pending && !Confirmations.discard(stage,
                    "Hay una venta, devolución o formulario sin guardar. Si cierras la aplicación, se perderá ese trabajo.")) {
                event.consume();
            }
        });
        stage.show();
        String recovery=DatabaseManager.takeRecoveryNotice();
        if(recovery!=null) {
            var notice=new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION,recovery,javafx.scene.control.ButtonType.OK);
            notice.initOwner(stage);notice.setHeaderText("Restauración de datos");pos.ui.AppDialogs.style(notice);notice.showAndWait();
        }
    }

    /** Takes the day's automatic copy without delaying the first screen. */
    private static void startDailyBackup() {
        var worker = new Thread(() -> {
            try {
                new pos.service.BackupService().createDailyAutomatic(java.time.LocalDate.now())
                        .ifPresent(info -> pos.util.AppLog.info("Respaldo automático guardado: " + info.file()));
            } catch (RuntimeException exception) {
                pos.util.AppLog.error("No se pudo guardar el respaldo automático diario", exception);
            }
        }, "pos-daily-backup");
        worker.setDaemon(true);
        worker.start();
    }

    public static void setRoot(String name) throws IOException {
        if(hasBusyWork()) return;
        if (productTask != null) {
            if (productTask.controller() instanceof WorkspaceScreen task && !task.canLeave()) { return; }
            restoreProductCatalog();
        }
        View view = views.get(name);
        if (view == null) {
            view = loadView(name);
            views.put(name, view);
        } else if (view.controller() instanceof WorkspaceScreen screen) {
            screen.onShown();
        }
        scene.setRoot(view.root());
        currentScreen = name;
    }

    public static <T> void showProductTask(String fxml, String title, java.util.function.Consumer<T> configure) throws IOException {
        View products = views.get("products");
        if (products == null || productTask != null) { throw new IllegalStateException("Abre la tarea desde el catálogo"); }
        View task = loadView(fxml);
        @SuppressWarnings("unchecked") T controller = (T) task.controller();
        configure.accept(controller);
        var workspaceLoader = new FXMLLoader(App.class.getResource("product-workspace.fxml"));
        Parent workspace = workspaceLoader.load();
        productWorkspace = workspaceLoader.getController();
        productWorkspace.configure(title, task.root());
        var shell = (javafx.scene.layout.BorderPane) products.root();
        catalogContent = shell.getCenter();
        productTask = task;
        shell.setCenter(workspace);
        javafx.application.Platform.runLater(() -> {
            if (productTask == task && task.controller() instanceof WorkspaceScreen screen) { screen.onShown(); }
        });
    }

    private static void restoreProductCatalog() {
        if (productTask == null) { return; }
        ((javafx.scene.layout.BorderPane) views.get("products").root()).setCenter(catalogContent);
        productTask = null; catalogContent = null; productWorkspace = null;
    }

    public static void finishProductTask(long productId, String message) {
        if (productTask == null) { return; }
        restoreProductCatalog();
        ((pos.controller.ProductController) views.get("products").controller()).taskCompleted(productId, message);
    }

    public static javafx.stage.Window window() { return scene == null ? null : scene.getWindow(); }

    public static void setProductTaskBusy(boolean busy) {
        if (productWorkspace != null) { productWorkspace.setBusy(busy); }
    }

    public static void showTicketPreview(long saleId) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("ticket-preview.fxml"));
        Parent root = loader.load();
        TicketPreviewController controller = loader.getController();
        controller.loadTicket(saleId);
        previewOrigin = currentScreen == null ? "history" : currentScreen;
        controller.setReturnToSale("new-sale".equals(previewOrigin));
        scene.setRoot(root);
        root.setFocusTraversable(true);
        root.requestFocus();
    }

    public static void returnFromTicketPreview() throws IOException {
        setRoot(previewOrigin);
        if("new-sale".equals(previewOrigin)) {
            var search=scene.getRoot().lookup("#productSearchField");
            if(search!=null) search.requestFocus();
        }
    }

    private static View loadView(String name) throws IOException {
        var loader = new FXMLLoader(App.class.getResource(name + ".fxml"));
        Parent root = loader.load();
        return new View(root, loader.getController());
    }

    public static void main(String[] args) { launch(); }
}
