package pos;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import pos.controller.BackupController;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;
import pos.service.*;

/** Stateful backup-screen review, called by the shared JavaFX test fixture. */
final class BackupUiReview {
    private final AtomicBoolean closeRequested=new AtomicBoolean();
    private final AtomicReference<Throwable> dialogFailure=new AtomicReference<>();
    private final Path output=Path.of("target","ui-review").toAbsolutePath().normalize();
    private Stage stage;
    private FXMLLoader loader;
    private BackupController controller;
    private Parent backupRoot;

    static void run() throws Exception {new BackupUiReview().review();}

    private void review() throws Exception {
        assertFalse(Platform.isFxApplicationThread(),"Run this helper from JUnit, not the FX thread");
        Path target=Path.of("target").toAbsolutePath().normalize();
        assertTrue(DatabaseManager.databasePath().toAbsolutePath().normalize().startsWith(target),
                "Backup UI review requires APPDATA inside this build's target directory");
        Files.createDirectories(output);
        Path fixture=Files.createTempDirectory(target,"backup-ui-");
        var category=new CategoryService(new CategoryRepository()).createCategory(
                "Respaldo UI "+System.nanoTime(),"fas-tag","#32A9D2");
        var product=new ProductService(new ProductRepository(),new CategoryRepository()).createProduct(
                new Product(0,category.id(),"Producto de borrador para respaldo "+System.nanoTime(),SaleUnit.UNIT,BigDecimal.valueOf(5000),null,true));
        Path live=fixture.resolve("fixture-live.db");
        new BackupRepository(DatabaseManager.databasePath()).create(live);
        var repository=new BackupRepository(live);
        var service=new BackupService(repository);
        Path valid=fixture.resolve("respaldo-del-negocio-con-nombre-largo-productos-ventas-y-existencias-20261129.db");
        service.create(valid);
        byte[] original=Files.readAllBytes(live);
        Path invalid=fixture.resolve("no-es-un-respaldo.db");
        Files.writeString(invalid,"Esto no es SQLite",StandardCharsets.UTF_8);
        try {
            fx(() -> {
                stage=new Stage();new App().start(stage);
                loader=new FXMLLoader(App.class.getResource("backups.fxml"));
                loader.setControllerFactory(type -> new BackupController(service,() -> closeRequested.set(true)));
                backupRoot=loader.load();controller=loader.getController();
                registerView("backups",backupRoot,controller);App.setRoot("backups");
                assertFalse(node("restoreDetails",Node.class).isVisible());
                assertTrue(node("restoreButton",Button.class).isDisabled());
                controller.inspectRestore(valid);
                assertTrue(controller.isBusy());assertFalse(controller.canLeave());
                for(String id:List.of("createButton","chooseButton","restoreButton","backButton")) assertTrue(node(id,Button.class).isDisabled(),id);
                assertTrue(node("progress",Node.class).isVisible());
                App.setRoot("primary");assertSame(backupRoot,stage.getScene().getRoot(),"Busy work blocks navigation");
                stage.fireEvent(new WindowEvent(stage,WindowEvent.WINDOW_CLOSE_REQUEST));
                assertTrue(stage.isShowing(),"Busy work blocks closing the test window");
                snapshot("backups-processing");return null;
            });
            await(() -> !controller.isBusy() && node("restoreDetails",Node.class).isVisible());
            fx(() -> {
                assertTrue(node("restoreSummary",Label.class).getText().contains(valid.getFileName().toString()));
                assertFalse(node("restoreButton",Button.class).isDisabled());assertTrue(controller.canLeave());
                assertEquals(javafx.scene.paint.Color.web("#526170"),node("restoreSummary",Label.class).getTextFill());
                for(int[] size:new int[][]{{1180,720},{900,560}}) {
                    resize(size[0],size[1]);
                    var pane=(ScrollPane)backupRoot.lookup(".history-scroll");
                    pos.ui.ScrollFocus.focus(pane,node("restoreButton",Button.class));
                    assertInside(pane,node("restoreButton",Button.class));
                    snapshot("backups-valid-"+size[0]);
                }
                controller.inspectRestore(invalid);
                assertFalse(node("restoreDetails",Node.class).isVisible());
                assertFalse(node("restoreDetails",Node.class).isManaged());
                assertTrue(node("restoreButton",Button.class).isDisabled());return null;
            });
            await(() -> !controller.isBusy() && !node("restoreStatus",Label.class).getText().isBlank());
            fx(() -> {
                assertFalse(node("restoreDetails",Node.class).isVisible());assertTrue(node("restoreButton",Button.class).isDisabled());
                assertNull(field(controller,"selected"));
                assertEquals(javafx.scene.paint.Color.web("#b73e39"),node("restoreStatus",Label.class).getTextFill());
                ((ScrollPane)backupRoot.lookup(".history-scroll")).setVvalue(1);
                snapshot("backups-invalid-900");controller.inspectRestore(valid);return null;
            });
            await(() -> !controller.isBusy() && node("restoreDetails",Node.class).isVisible());
            fx(() -> {
                respond(false,valid.getFileName().toString());node("restoreButton",Button.class).fire();
                assertNoDialogFailure();assertFalse(closeRequested.get());assertFalse(Files.exists(repository.pendingPath()));return null;
            });
            assertArrayEquals(original,Files.readAllBytes(live),"Cancelling must not alter the fixture database");
            fx(() -> {
                App.setRoot("new-sale");Parent saleRoot=stage.getScene().getRoot();saleRoot.applyCss();saleRoot.layout();
                @SuppressWarnings("unchecked") var table=(TableView<Product>)saleRoot.lookup("#availableProductsTable");
                table.setItems(javafx.collections.FXCollections.observableArrayList(product));table.getSelectionModel().selectFirst();
                ((TextField)saleRoot.lookup("#entryAmountField")).setText("1");
                invoke(viewController("new-sale"),"addSelectedProduct");assertTrue(App.hasPendingChanges());
                App.setRoot("backups");
                // A broken guard must fail this test rather than leave an unanswered modal dialog.
                cancelUnexpectedDialog();node("restoreButton",Button.class).fire();
                assertTrue(node("restoreStatus",Label.class).getText().contains("pendientes"));
                assertFalse(closeRequested.get());assertFalse(Files.exists(repository.pendingPath()));
                ((ScrollPane)backupRoot.lookup(".history-scroll")).setVvalue(1);
                snapshot("backups-pending-sale-900");return null;
            });
            fx(() -> {
                assertNoDialogFailure();App.setRoot("new-sale");
                respond(true,null);invoke(viewController("new-sale"),"clearCart");assertNoDialogFailure();
                assertFalse(App.hasPendingChanges());App.setRoot("backups");
                respond(true,valid.getFileName().toString());node("restoreButton",Button.class).fire();
                assertNoDialogFailure();return null;
            });
            await(() -> closeRequested.get() && !controller.isBusy());
            assertTrue(Files.isRegularFile(repository.pendingPath()),"Restore prepares a private fixture for next startup");
            assertArrayEquals(original,Files.readAllBytes(live),"Preparing restore must not hot-replace the live fixture");
            fx(() -> {assertTrue(stage.isShowing(),"Injected close callback must not terminate JavaFX or close another window");return null;});
        } finally {
            if(stage!=null) fx(() -> {
                stage.hide();stage.getScene().setRoot(new Group());
                var views=App.class.getDeclaredField("views");views.setAccessible(true);((Map<?,?>)views.get(null)).clear();
                var scene=App.class.getDeclaredField("scene");scene.setAccessible(true);scene.set(null,null);return null;
            });
        }
    }

    private void respond(boolean accept,String expectedFile) {
        Platform.runLater(() -> {
            for(Window window:List.copyOf(Window.getWindows())) if(window.isShowing() && window.getScene()!=null && window.getScene().getRoot() instanceof DialogPane pane) {
                try {if(expectedFile!=null) assertTrue(pane.getContentText().contains(expectedFile),"Confirmation identifies the selected backup");}
                catch(Throwable failure) {dialogFailure.set(failure);}
                var action=pane.getButtonTypes().stream().filter(type -> type.getButtonData()==(accept?ButtonBar.ButtonData.OK_DONE:ButtonBar.ButtonData.CANCEL_CLOSE)).findFirst().orElse(null);
                var button=action==null?null:(Button)pane.lookupButton(action);
                if(button!=null) button.fire();else {dialogFailure.set(new AssertionError("Confirmation has no expected action"));window.hide();}
                return;
            }
            dialogFailure.set(new AssertionError("Expected confirmation was not shown"));
        });
    }
    private void cancelUnexpectedDialog() {
        Platform.runLater(() -> {
            for(Window window:List.copyOf(Window.getWindows())) if(window.isShowing() && window.getScene()!=null && window.getScene().getRoot() instanceof DialogPane pane) {
                dialogFailure.set(new AssertionError("Pending sale must block restore before confirmation"));
                var action=pane.getButtonTypes().stream().filter(type -> type.getButtonData()==ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().orElse(null);
                var cancel=action==null?null:(Button)pane.lookupButton(action);if(cancel!=null) cancel.fire();else window.hide();
            }
        });
    }
    private void assertNoDialogFailure() {assertNull(dialogFailure.get(),() -> Objects.toString(dialogFailure.get()));}
    private <T> T node(String name,Class<T> type) {return type.cast(loader.getNamespace().get(name));}
    private static Object field(Object owner,String name) throws Exception {var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static void invoke(Object owner,String name) throws Exception {Method method=owner.getClass().getDeclaredMethod(name);method.setAccessible(true);method.invoke(owner);}
    private static void registerView(String name,Parent root,Object controller) throws Exception {
        var f=App.class.getDeclaredField("views");f.setAccessible(true);
        @SuppressWarnings("unchecked") var views=(Map<String,Object>)f.get(null);
        var type=Class.forName("pos.App$View");var constructor=type.getDeclaredConstructor(Parent.class,Object.class);constructor.setAccessible(true);
        views.put(name,constructor.newInstance(root,controller));
    }
    private static Object viewController(String name) throws Exception {
        var f=App.class.getDeclaredField("views");f.setAccessible(true);var view=((Map<?,?>)f.get(null)).get(name);
        var method=view.getClass().getDeclaredMethod("controller");method.setAccessible(true);return method.invoke(view);
    }
    private void resize(int width,int height) {
        stage.setWidth(width+stage.getWidth()-stage.getScene().getWidth());
        stage.setHeight(height+stage.getHeight()-stage.getScene().getHeight());
        backupRoot.resize(width,height);backupRoot.applyCss();backupRoot.layout();
    }
    private static void assertInside(ScrollPane pane,Control control) {
        pane.getScene().getRoot().applyCss();pane.getScene().getRoot().layout();
        var viewport=pane.lookup(".viewport");assertNotNull(viewport);
        var outer=viewport.localToScene(viewport.getBoundsInLocal());var inner=control.localToScene(control.getBoundsInLocal());
        assertTrue(inner.getMinY()>=outer.getMinY()-2 && inner.getMaxY()<=outer.getMaxY()+2,"Restore action must be reachable in the compact viewport");
    }
    private void snapshot(String name) throws Exception {
        backupRoot.applyCss();backupRoot.layout();var image=backupRoot.snapshot(null,null);
        var outputImage=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<outputImage.getHeight();y++) for(int x=0;x<outputImage.getWidth();x++) outputImage.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(outputImage,"png",output.resolve(name+".png").toFile());
    }
    private static <T> T fx(Callable<T> call) throws Exception {
        var task=new FutureTask<T>(call);Platform.runLater(task);return task.get(25,TimeUnit.SECONDS);
    }
    private static void await(Callable<Boolean> condition) throws Exception {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
        while(System.nanoTime()<deadline) {if(fx(condition)) return;Thread.sleep(25);}
        fail("The backup task did not reach its expected UI state");
    }
}