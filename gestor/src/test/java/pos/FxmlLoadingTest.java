package pos;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pos.database.DatabaseManager;

class FxmlLoadingTest {
    @BeforeAll
    static void initializeJavaFx() throws Exception {
        DatabaseManager.initialize();
        var started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(20, TimeUnit.SECONDS), "JavaFX startup timed out");
        Platform.setImplicitExit(false);
    }

    @Test
    void allScreensLoadWithTheirMovedControllersAndEventHandlers() throws Exception {
        var task = new FutureTask<Void>(() -> {
            for (String name : List.of("primary", "categories", "products", "new-sale",
                    "history", "secondary", "ticket-preview", "product-import", "receipt-import", "product-form", "stock", "product-workspace", "backups")) {
                var resource = App.class.getResource(name + ".fxml");
                assertNotNull(resource, name);
                var loader = new FXMLLoader(resource);
                Parent root = loader.load();
                assertNotNull(root, name);
                for (var node : root.lookupAll("*")) {
                    for (String style : node.getStyleClass()) {
                        assertFalse(style.contains(" "), "Invalid combined CSS class: " + style);
                    }
                }
                if (name.equals("product-import")) {
                    @SuppressWarnings("unchecked")
                    var table = (javafx.scene.control.TableView<pos.model.ProductImportRow>) root.lookup("#previewTable");
                    table.getItems().setAll(
                        new pos.model.ProductImportRow(2,"Yogur natural","Salados","Unidad","5000",null,""),
                        new pos.model.ProductImportRow(3,"Torta de chocolate","No existe","Peso","45000",null,"La categoria debe existir y estar activa")
                    );
                    var confirm = (javafx.scene.control.Button) root.lookup("#importButton");
                    assertTrue(confirm.isDisabled(), "Import must require a validated preview");
                }
                if (name.equals("receipt-import")) {
                    var method = loader.getController().getClass().getDeclaredMethod("setCandidates", java.util.List.class);
                    method.setAccessible(true);
                    method.invoke(loader.getController(), List.of(
                        new pos.model.ReceiptCandidate("YOGUR NATURAL 1L    6    8000    48000", "YOGUR NATURAL 1L", "Revisar posible producto nuevo",new pos.model.ReceiptAmounts(new java.math.BigDecimal("6"),8000L,48000L,"Importes coherentes; revisar nombre")),
                        new pos.model.ReceiptCandidate("GALLETAS AVENA    2    5000    10000", "GALLETAS AVENA", "Revisar posible producto nuevo")
                    ));
                    var table = (javafx.scene.control.TableView<?>) loader.getNamespace().get("draftTable");
                    assertEquals(2, table.getItems().size());
                    assertEquals(false, table.getColumns().get(0).getCellData(0), "OCR must not select rows automatically");
                    assertNull(table.getSelectionModel().getSelectedItem(),"Reading must wait for the user to choose a product");
                    assertFalse(((javafx.scene.control.ScrollPane)loader.getNamespace().get("editorScroll")).isVisible());
                    table.getSelectionModel().selectFirst();
                    var namespace=loader.getNamespace();
                    var nameEditor=(javafx.scene.control.TextField)namespace.get("nameEditor");
                    var priceEditor=(javafx.scene.control.TextField)namespace.get("salePriceEditor");
                    @SuppressWarnings("unchecked") var categoryEditor=(javafx.scene.control.ComboBox<pos.model.Category>)namespace.get("categoryEditor");
                    @SuppressWarnings("unchecked") var modeEditor=(javafx.scene.control.ComboBox<pos.model.SaleUnit>)namespace.get("modeEditor");
                    var include=(javafx.scene.control.CheckBox)namespace.get("includeEditor");
                    var save=(javafx.scene.control.Button)namespace.get("saveButton");
                    assertNull(categoryEditor.getValue(),"Category requires review");assertNull(modeEditor.getValue(),"Mode requires review");
                    assertEquals("",priceEditor.getText(),"Purchase cost must not become a sale price");
                    assertEquals("8.000",table.getColumns().get(3).getCellData(0));assertEquals("48.000",table.getColumns().get(4).getCellData(0));
                    assertTrue(save.isDisabled());
                    nameEditor.setText("Yogur natural revisado");priceEditor.setText("12000");
                    categoryEditor.getSelectionModel().selectFirst();modeEditor.setValue(pos.model.SaleUnit.UNIT);include.setSelected(true);
                    assertFalse(save.isDisabled(),"Complete selected row should be saveable");
                    var toggle=loader.getController().getClass().getDeclaredMethod("toggleInclude");toggle.setAccessible(true);toggle.invoke(loader.getController());assertTrue(save.isDisabled());toggle.invoke(loader.getController());assertFalse(save.isDisabled());
                    table.getSelectionModel().select(1);assertEquals("",priceEditor.getText(),"Switching rows must not copy prices");assertFalse(include.isSelected());
                    table.getSelectionModel().select(0);assertEquals("12000",priceEditor.getText());assertEquals("Yogur natural revisado",nameEditor.getText());
                    var add=loader.getController().getClass().getDeclaredMethod("addRow");add.setAccessible(true);add.invoke(loader.getController());
                    assertEquals(3,table.getItems().size());assertEquals(2,table.getSelectionModel().getSelectedIndex());
                    assertEquals("",priceEditor.getText());assertNull(categoryEditor.getValue());assertNull(modeEditor.getValue());
                    var remove=loader.getController().getClass().getDeclaredMethod("removeRow");remove.setAccessible(true);remove.invoke(loader.getController());
                    assertEquals(2,table.getItems().size());assertNull(table.getSelectionModel().getSelectedItem());
                    assertFalse(((javafx.scene.control.ScrollPane)namespace.get("editorScroll")).isVisible());
                    table.getSelectionModel().selectFirst();assertEquals("12000",priceEditor.getText());

                }
                if (List.of("primary", "new-sale", "history", "products", "product-import", "receipt-import").contains(name)) {
                    for (int width : new int[]{1180, 1366}) {
                        var scene = new javafx.scene.Scene(root, width, 720);
                        scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
                        root.applyCss();
                        root.layout();
                        var snapshot = root.snapshot(null, null);
                        var output = new java.awt.image.BufferedImage(width, 720, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                        var reader = snapshot.getPixelReader();
                        for (int y = 0; y < 720; y++) for (int x = 0; x < width; x++) output.setRGB(x, y, reader.getArgb(x,y));
                        var directory = java.nio.file.Path.of("target", "ui-review");
                        java.nio.file.Files.createDirectories(directory);
                        javax.imageio.ImageIO.write(output, "png", directory.resolve(name + "-" + width + ".png").toFile());
                        for (var node : root.lookupAll(".panel-card")) {
                            var bounds = node.localToScene(node.getBoundsInLocal());
                            assertTrue(bounds.getMaxX() <= width + 1, name + " panel exceeds window width: " + bounds);
                        }
                        scene.setRoot(new javafx.scene.Group());
                    }
                }
                assertEquals("pos.controller", loader.getController().getClass().getPackageName(), name);
            }
            return null;
        });
        Platform.runLater(task);
        task.get(30, TimeUnit.SECONDS);
    }
    private static Object invoke(Object controller, String method) throws Exception {
        var action = controller.getClass().getDeclaredMethod(method);
        action.setAccessible(true); return action.invoke(controller);
    }

    private static <T> T onFx(java.util.concurrent.Callable<T> action) throws Exception {
        var task = new FutureTask<T>(action); Platform.runLater(task); return task.get(30, TimeUnit.SECONDS);
    }

    private static pos.model.Product product(String name) {
        var categories = new pos.repository.CategoryRepository();
        long category = categories.findAllActive().getFirst().id();
        return new pos.service.ProductService(new pos.repository.ProductRepository(), categories).createProduct(
                new pos.model.Product(0, category, name, pos.model.SaleUnit.UNIT, new java.math.BigDecimal("5000"), null, true));
    }

    @Test void navigationPreservesCartAndCategoryDraft() throws Exception {
        var item = product("UX navegación " + System.nanoTime());
        onFx(() -> {
            var sceneField = App.class.getDeclaredField("scene"); sceneField.setAccessible(true);
            sceneField.set(null, new javafx.scene.Scene(new javafx.scene.Group()));
            App.setRoot("new-sale");
            var scene = (javafx.scene.Scene) sceneField.get(null);
            var saleRoot = scene.getRoot();
            @SuppressWarnings("unchecked") var available = (javafx.scene.control.TableView<pos.model.Product>)saleRoot.lookup("#availableProductsTable");
            available.getItems().setAll(item); available.getSelectionModel().select(item);
            ((javafx.scene.control.TextField)saleRoot.lookup("#entryAmountField")).setText("3");
            // Invoke the same controller handler used by the Add button.
            var viewsField = App.class.getDeclaredField("views"); viewsField.setAccessible(true);
            var views = (java.util.Map<?, ?>) viewsField.get(null);
            var view = views.get("new-sale"); var getter = view.getClass().getDeclaredMethod("controller"); getter.setAccessible(true);
            invoke(getter.invoke(view), "addSelectedProduct");
            var cartField = getter.invoke(view).getClass().getDeclaredField("cartTable"); cartField.setAccessible(true);
            var cart = (javafx.scene.control.TableView<?>)cartField.get(getter.invoke(view));
            assertEquals(1, cart.getItems().size());
            App.setRoot("categories"); var categoryRoot = scene.getRoot();
            ((javafx.scene.control.TextField)categoryRoot.lookup("#nameField")).setText("Borrador sin guardar");
            App.setRoot("products"); App.setRoot("new-sale");
            assertSame(saleRoot, scene.getRoot()); assertEquals(1, cart.getItems().size());
            App.setRoot("categories");
            assertSame(categoryRoot, scene.getRoot());
            assertEquals("Borrador sin guardar", ((javafx.scene.control.TextField)categoryRoot.lookup("#nameField")).getText());
            views.clear(); sceneField.set(null, null);
            return null;
        });
    }

    @Test void clearingProductSearchAfterReloadRestoresFullCatalogue() throws Exception {
        String prefix = "UX filtro " + System.nanoTime();
        var first = product(prefix + " primero"); var second = product(prefix + " segundo");
        onFx(() -> {
            var loader = new FXMLLoader(App.class.getResource("products.fxml")); Parent root = loader.load();
            var search = (javafx.scene.control.TextField)root.lookup("#searchField");
            var inactive = (javafx.scene.control.CheckBox)root.lookup("#includeInactiveCheckBox");
            @SuppressWarnings("unchecked") var table = (javafx.scene.control.TableView<pos.model.Product>)root.lookup("#productTable");
            search.setText(first.name()); assertEquals(1,table.getItems().size());
            inactive.setSelected(true); search.clear();
            assertTrue(table.getItems().stream().anyMatch(value -> value.id() == second.id()));
            assertTrue(table.getContextMenu().getItems().get(1).isDisable());
            table.getSelectionModel().select(first);
            assertFalse(table.getContextMenu().getItems().get(1).isDisable());
            return null;
        });
    }

    @Test void productDialogKeepsExplicitModeAndDetectsUnsavedChanges() throws Exception {
        var original = product("UX editar " + System.nanoTime());
        onFx(() -> {
            var loader = new FXMLLoader(App.class.getResource("product-form.fxml")); Parent root = loader.load();
            var stage = new javafx.stage.Stage(); stage.setScene(new javafx.scene.Scene(root));
            pos.controller.ProductFormController controller = loader.getController(); controller.configure(original);
            var field = (javafx.scene.control.TextField)loader.getNamespace().get("nameField");
            assertEquals(original.name(), field.getText()); assertFalse(controller.hasPendingWork());
            assertEquals("Guardar cambios", ((javafx.scene.control.Button)root.lookup("#saveButton")).getText());
            assertSame(field, ((javafx.scene.control.Label)loader.getNamespace().get("nameLabel")).getLabelFor());
            var priceField=(javafx.scene.control.TextField)loader.getNamespace().get("priceField");
            priceField.setText("0"); invoke(controller,"save"); assertEquals(0,controller.getSavedId());
            assertTrue(priceField.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")));
            assertNotNull(priceField.getAccessibleHelp()); priceField.setText("5000");
            field.setText(original.name() + " corregido"); assertTrue(controller.hasPendingWork());
            invoke(controller,"save"); assertEquals(original.id(), controller.getSavedId());
            assertEquals(field.getText(),new pos.repository.ProductRepository().findById(original.id()).name());
            stage.getScene().getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            root.applyCss(); root.layout();
            var snapshot = root.snapshot(null,null);
            int width=(int)snapshot.getWidth(), height=(int)snapshot.getHeight();
            var output=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<height;y++) for(int x=0;x<width;x++) output.setRGB(x,y,snapshot.getPixelReader().getArgb(x,y));
            java.nio.file.Files.createDirectories(java.nio.file.Path.of("target","ui-review"));
            javax.imageio.ImageIO.write(output,"png",java.nio.file.Path.of("target","ui-review","product-form.png").toFile());
            stage.close(); return null;
        });
    }

    @Test void manualDuplicatesMatchImportIdentityIncludingInactiveProducts() {
        String name = "UX duplicado " + System.nanoTime();
        var existing = product(name);
        var service = new pos.service.ProductService(new pos.repository.ProductRepository(), new pos.repository.CategoryRepository());
        service.setProductActive(existing.id(),false);
        assertThrows(pos.service.ValidationException.class, () -> product(name.toUpperCase(java.util.Locale.ROOT)));
    }

    @Test void saleReturnsCommittedReceiptWithoutAFollowupLookup() throws Exception {
        var item = product("UX ticket " + System.nanoTime());
        var repository = new pos.repository.SaleRepository() {
            @Override public String findTicketNumber(long id) { throw new AssertionError("No post-commit lookup should be needed"); }
        };
        var saved = new pos.service.SaleService(repository).createSaleWithReceipt(
                List.of(new pos.model.SaleDetail(item.id(),2,null)),
                List.of(new pos.model.SalePayment(pos.model.PaymentMethod.CASH,10000L,10000L)));
        assertTrue(saved.id()>0); assertNotNull(saved.ticketNumber());
        assertEquals(saved.ticketNumber(),new pos.repository.SaleRepository().findTicketNumber(saved.id()));
    }

    private static void cancelNextConfirmation() {
        Platform.runLater(() -> {
            for (var window : List.copyOf(javafx.stage.Window.getWindows())) {
                if (window.getScene() != null && window.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane) {
                    pane.getButtonTypes().stream().filter(type -> type.getButtonData() == javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE)
                            .findFirst().ifPresent(type -> ((javafx.scene.control.Button)pane.lookupButton(type)).fire());
                }
            }
        });
    }

    @Test void catalogueTasksUseOneWindowAndProtectPendingWork() throws Exception {
        onFx(() -> {
            var stage = new javafx.stage.Stage(); new App().start(stage);
            try {
                App.setRoot("products");
                var scene = stage.getScene(); var shell = (javafx.scene.layout.BorderPane)scene.getRoot();
                var catalogue = shell.getCenter();
                long windowCount = javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).count();
                var holder = new java.util.concurrent.atomic.AtomicReference<pos.controller.ReceiptImportController>();
                App.<pos.controller.ReceiptImportController>showProductTask("receipt-import","Revisar ticket",holder::set);
                var controller = holder.get();
                shell.resize(scene.getWidth(),scene.getHeight()); shell.applyCss(); shell.layout();
                var save = shell.lookup("#saveButton"); assertNotNull(save);
                var bounds = save.localToScene(save.getBoundsInLocal());
                assertTrue(bounds.getMaxY() <= scene.getHeight(), "Receipt save action must remain inside the main window");
                saveSnapshot(shell, "receipt-single-window");
                var candidates = controller.getClass().getDeclaredMethod("setCandidates", List.class); candidates.setAccessible(true);
                candidates.invoke(controller,List.of(new pos.model.ReceiptCandidate("YOGUR", "YOGUR", "Revisar")));
                ((javafx.scene.control.TableView<?>)receiptControl(controller,"draftTable")).getSelectionModel().selectFirst();
                var editor = controller.getClass().getDeclaredField("nameEditor"); editor.setAccessible(true);
                var field = (javafx.scene.control.TextField)editor.get(controller); field.setText("Yogur corregido");
                assertSame(shell,scene.getRoot()); assertNotSame(catalogue,shell.getCenter());
                assertEquals(windowCount,javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).count());
                cancelNextConfirmation(); invoke(controller,"close");
                assertNotSame(catalogue,shell.getCenter()); assertEquals("Yogur corregido",field.getText());
                cancelNextConfirmation(); stage.fireEvent(new javafx.stage.WindowEvent(stage, javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST));
                assertTrue(stage.isShowing()); assertEquals("Yogur corregido",field.getText());
                var saved = controller.getClass().getDeclaredField("saved"); saved.setAccessible(true); saved.set(controller,true);
                var busy = controller.getClass().getDeclaredField("busy"); busy.setAccessible(true); busy.set(controller,true);
                assertTrue(controller.canLeave(), "Saved results can leave even before the task callback clears busy");
                App.finishProductTask(0,"Productos guardados"); assertSame(catalogue,shell.getCenter());
                App.<pos.controller.ProductImportController>showProductTask("product-import","Importar Excel", value -> { });
                assertSame(shell,scene.getRoot());
                shell.applyCss(); shell.layout(); saveSnapshot(shell,"excel-single-window");
                App.setRoot("products"); assertSame(catalogue,shell.getCenter());
                App.<pos.controller.ProductFormController>showProductTask("product-form","Nuevo producto", value -> value.configure(null));
                assertSame(shell,scene.getRoot());
                assertEquals(windowCount,javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).count());
                shell.applyCss(); shell.layout(); saveSnapshot(shell,"product-form-single-window");
                App.setRoot("products"); assertSame(catalogue,shell.getCenter());
            } finally { stage.hide(); }
            return null;
        });
    }

    @Test void changingSaleCanBeCancelledWithoutLosingRefundReason() throws Exception {
        var item = product("UX devolución " + System.nanoTime());
        var sales = new pos.service.SaleService(new pos.repository.SaleRepository());
        for(int count=0;count<2;count++) sales.createSale(List.of(new pos.model.SaleDetail(item.id(),1,null)),
                List.of(new pos.model.SalePayment(pos.model.PaymentMethod.CASH,5000L,5000L)));
        var holder = new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();
        var original = new java.util.concurrent.atomic.AtomicReference<Object>();
        var owner = new java.util.concurrent.atomic.AtomicReference<javafx.stage.Stage>();
        onFx(() -> {
            var loader = new FXMLLoader(App.class.getResource("history.fxml")); Parent root = loader.load(); holder.set(loader);
            var stage = new javafx.stage.Stage(); stage.setScene(new javafx.scene.Scene(root)); owner.set(stage);
            @SuppressWarnings("unchecked") var table = (javafx.scene.control.TableView<pos.model.SaleSummary>)root.lookup("#salesTable");
            original.set(table.getSelectionModel().getSelectedItem());
            ((javafx.scene.control.TextField)loader.getNamespace().get("refundReasonField")).setText("Motivo pendiente");
            cancelNextConfirmation(); table.getSelectionModel().selectLast();
            return null;
        });
        // Selection restoration is queued after JavaFX's own selection update finishes.
        onFx(() -> {
            var root = holder.get().getRoot();
            var table = (javafx.scene.control.TableView<?>)((Parent)root).lookup("#salesTable");
            assertEquals(original.get(),table.getSelectionModel().getSelectedItem());
            assertEquals("Motivo pendiente",((javafx.scene.control.TextField)holder.get().getNamespace().get("refundReasonField")).getText());
            owner.get().hide(); return null;
        });
    }

    private static void saveSnapshot(Parent root, String name) throws Exception {
        root.applyCss(); root.layout();
        var snapshot=root.snapshot(null,null); int width=(int)snapshot.getWidth(),height=(int)snapshot.getHeight();
        var output=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) output.setRGB(x,y,snapshot.getPixelReader().getArgb(x,y));
        var path=java.nio.file.Path.of("target","ui-review",name+".png");java.nio.file.Files.createDirectories(path.getParent());
        javax.imageio.ImageIO.write(output,"png",path.toFile());
    }

    @Test void receiptValidationUpdatesWhenEditingAndSelectingDuplicates() throws Exception {
        var existing=product("UX live match "+System.nanoTime());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();
            var controller=loader.getController();var set=controller.getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
            String fresh="UX new receipt "+System.nanoTime();
            set.invoke(controller,List.of(new pos.model.ReceiptCandidate("SOURCE",existing.name(),"Revisar"),new pos.model.ReceiptCandidate("SOURCE",fresh,"Revisar")));
            var ns=loader.getNamespace();var table=(javafx.scene.control.TableView<?>)ns.get("draftTable");
            table.getSelectionModel().selectFirst();
            var name=(javafx.scene.control.TextField)ns.get("nameEditor");var price=(javafx.scene.control.TextField)ns.get("salePriceEditor");
            @SuppressWarnings("unchecked") var categories=(javafx.scene.control.ComboBox<pos.model.Category>)ns.get("categoryEditor");
            @SuppressWarnings("unchecked") var modes=(javafx.scene.control.ComboBox<pos.model.SaleUnit>)ns.get("modeEditor");
            var include=(javafx.scene.control.CheckBox)ns.get("includeEditor");var save=(javafx.scene.control.Button)ns.get("saveButton");
            var category=categories.getItems().stream().filter(value -> value.id()==existing.categoryId()).findFirst().orElseThrow();
            categories.setValue(category);modes.setValue(pos.model.SaleUnit.UNIT);price.setText("6000");include.setSelected(true);
            assertTrue(save.isDisabled());assertTrue(table.getColumns().get(5).getCellData(0).toString().contains("Ya existe"));
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            saveSnapshot(root,"receipt-live-validation");
            name.setText(fresh);assertFalse(save.isDisabled());
            table.getSelectionModel().select(1);categories.setValue(category);modes.setValue(pos.model.SaleUnit.UNIT);price.setText("6000");include.setSelected(true);
            assertTrue(save.isDisabled());assertTrue(table.getColumns().get(5).getCellData(0).toString().contains("Repetido"));
            include.setSelected(false);assertFalse(save.isDisabled());
            table.getSelectionModel().selectFirst();name.setText("x".repeat(101));assertTrue(save.isDisabled());name.setText(fresh);assertFalse(save.isDisabled());
            return null;
        });
    }

    @Test void cancellingAReadWaitsForWorkerExitAndPreservesCorrections() throws Exception {
        var started=new CountDownLatch(1);var release=new CountDownLatch(1);
        var resultApplied=new java.util.concurrent.atomic.AtomicBoolean();
        var holder=new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();
        try {
            onFx(() -> {
                var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));loader.load();holder.set(loader);
                var controller=loader.getController();var set=controller.getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
                set.invoke(controller,List.of(new pos.model.ReceiptCandidate("SOURCE","Yogur","Revisar")));
                ((javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable")).getSelectionModel().selectFirst();
                ((javafx.scene.control.TextField)loader.getNamespace().get("nameEditor")).setText("Corrección pendiente");
                var task=new javafx.concurrent.Task<String>() {
                    @Override protected String call() {
                        started.countDown();
                        // Simulate a native OCR call which cannot be interrupted immediately.
                        while(release.getCount()>0) {try {release.await();}catch(InterruptedException ignored) { }}
                        return "late result";
                    }
                };
                var run=controller.getClass().getDeclaredMethod("run",javafx.concurrent.Task.class,java.util.function.Consumer.class);run.setAccessible(true);
                run.invoke(controller,task,(java.util.function.Consumer<String>)value -> resultApplied.set(true));
                assertTrue(((javafx.scene.layout.VBox)loader.getNamespace().get("loadingPane")).isVisible());
                assertFalse(((javafx.scene.control.ScrollPane)loader.getNamespace().get("welcomePane")).isVisible());
                assertFalse(((javafx.scene.control.TabPane)loader.getNamespace().get("workTabs")).isVisible());
                return null;
            });
            assertTrue(started.await(10,TimeUnit.SECONDS));
            onFx(() -> {
                var controller=(pos.controller.ReceiptImportController)holder.get().getController();invoke(controller,"cancelReading");
                assertTrue(controller.isBusy(),"Do not release the workspace while native code is still running");
                assertTrue(((javafx.scene.control.Button)holder.get().getNamespace().get("cancelReadingButton")).isDisabled());
                assertEquals("Corrección pendiente",((javafx.scene.control.TextField)holder.get().getNamespace().get("nameEditor")).getText());
                return null;
            });
            release.countDown();
            for(int attempt=0;attempt<100 && onFx(() -> ((pos.controller.ReceiptImportController)holder.get().getController()).isBusy());attempt++) {Thread.sleep(10);}
            onFx(() -> {
                assertFalse(((pos.controller.ReceiptImportController)holder.get().getController()).isBusy());assertFalse(resultApplied.get());
                assertEquals("Corrección pendiente",((javafx.scene.control.TextField)holder.get().getNamespace().get("nameEditor")).getText());
                assertTrue(((javafx.scene.control.Label)holder.get().getNamespace().get("statusLabel")).getText().contains("cancelada"));return null;
            });
        } finally {release.countDown();}
    }

    @Test void receiptWritesCannotBeCancelledPartwayThrough() throws Exception {
        var started=new CountDownLatch(1);var release=new CountDownLatch(1);var applied=new java.util.concurrent.atomic.AtomicBoolean();
        var holder=new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();
        var task=new javafx.concurrent.Task<Integer>() {
            @Override protected Integer call() throws Exception {started.countDown();release.await();return 1;}
        };
        try {
            onFx(() -> {
                var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));loader.load();holder.set(loader);
                var controller=loader.getController();
                var run=controller.getClass().getDeclaredMethod("run",javafx.concurrent.Task.class,java.util.function.Consumer.class,boolean.class);run.setAccessible(true);
                run.invoke(controller,task,(java.util.function.Consumer<Integer>)value -> applied.set(true),false);return null;
            });
            assertTrue(started.await(10,TimeUnit.SECONDS));
            onFx(() -> {
                invoke(holder.get().getController(),"cancelReading");assertFalse(task.isCancelled());
                assertFalse(((javafx.scene.control.Button)holder.get().getNamespace().get("cancelReadingButton")).isVisible());return null;
            });
            release.countDown();
            for(int attempt=0;attempt<100 && !applied.get();attempt++) {Thread.sleep(10);}
            assertTrue(applied.get());
        } finally {release.countDown();}
    }

    @Test void failedReplacementPhotoKeepsPreviousPhotoMetadataAndCorrections() throws Exception {
        var holder=new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();
        byte[] previousPhoto=new byte[]{1,2,3};var previousPath=java.nio.file.Path.of("previous-photo.jpg");
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));loader.load();holder.set(loader);
            var controller=loader.getController();
            var set=controller.getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
            set.invoke(controller,List.of(new pos.model.ReceiptCandidate("SOURCE","Yogur","Revisar")));
                ((javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable")).getSelectionModel().selectFirst();
            ((javafx.scene.control.TextField)loader.getNamespace().get("nameEditor")).setText("Corrección conservada");
            for(String name:List.of("imagePath","displayedPng","rotation")) {
                var field=controller.getClass().getDeclaredField(name);field.setAccessible(true);
                field.set(controller,name.equals("imagePath") ? previousPath : name.equals("displayedPng") ? previousPhoto : 1);
            }
            ((javafx.scene.control.Label)loader.getNamespace().get("fileLabel")).setText("previous-photo.jpg");
            var read=controller.getClass().getDeclaredMethod("readPhoto",java.nio.file.Path.class,int.class,boolean.class);read.setAccessible(true);
            var requested=java.nio.file.Path.of("target","missing-photo-"+System.nanoTime()+".jpg");
            read.invoke(controller,requested,2,false);
            assertEquals("Cargando imagen",((javafx.scene.control.Label)loader.getNamespace().get("loadingTitle")).getText());
            assertEquals(requested.getFileName().toString(),((javafx.scene.control.Label)loader.getNamespace().get("loadingFileLabel")).getText());
            assertTrue(((javafx.scene.layout.VBox)loader.getNamespace().get("loadingPane")).isVisible());
            assertFalse(((javafx.scene.layout.HBox)loader.getNamespace().get("receiptFooter")).isVisible());
            assertFalse(((javafx.scene.control.TitledPane)loader.getNamespace().get("receiptHelpPane")).isVisible());
            assertFalse(((javafx.scene.control.ScrollPane)loader.getNamespace().get("welcomePane")).isVisible());
            Parent root=loader.getRoot();var scene=new javafx.scene.Scene(root,1180,720);
            scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());saveSnapshot(root,"receipt-loading-image");
            return null;
        });
        for(int attempt=0;attempt<100 && onFx(() -> ((pos.controller.ReceiptImportController)holder.get().getController()).isBusy());attempt++) {Thread.sleep(10);}
        onFx(() -> {
            var controller=(pos.controller.ReceiptImportController)holder.get().getController();assertFalse(controller.isBusy());
            var path=controller.getClass().getDeclaredField("imagePath");path.setAccessible(true);assertEquals(previousPath,path.get(controller));
            var photo=controller.getClass().getDeclaredField("displayedPng");photo.setAccessible(true);assertSame(previousPhoto,photo.get(controller));
            assertEquals("previous-photo.jpg",((javafx.scene.control.Label)holder.get().getNamespace().get("fileLabel")).getText());
            assertEquals("Corrección conservada",((javafx.scene.control.TextField)holder.get().getNamespace().get("nameEditor")).getText());return null;
        });
    }

    @Test void excelCancellationAndFailurePreservePreviewAndShowProgress() throws Exception {
        var started=new CountDownLatch(1);var release=new CountDownLatch(1);
        var applied=new java.util.concurrent.atomic.AtomicBoolean();var holder=new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();
        var row=new pos.model.ProductImportRow(2,"Vista previa anterior","Postres","Unidad","5000",null,"");
        var original=new pos.model.ProductImportPreview(List.of(row));
        try {
            onFx(() -> {
                var loader=new FXMLLoader(App.class.getResource("product-import.fxml"));loader.load();holder.set(loader);
                var controller=loader.getController();
                var field=controller.getClass().getDeclaredField("preview");field.setAccessible(true);field.set(controller,original);
                var path=controller.getClass().getDeclaredField("previewPath");path.setAccessible(true);path.set(controller,java.nio.file.Path.of("original.xlsx"));
                @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.ProductImportRow>)loader.getNamespace().get("previewTable");table.getItems().setAll(row);
                ((javafx.scene.control.Label)loader.getNamespace().get("fileLabel")).setText("original.xlsx");
                var task=new javafx.concurrent.Task<String>() {
                    @Override protected String call() {
                        updateProgress(1,4);updateMessage("Revisando fila 2 de 5");started.countDown();
                        while(release.getCount()>0) {try {release.await();}catch(InterruptedException ignored) { }}
                        return "late";
                    }
                };
                var run=controller.getClass().getDeclaredMethod("run",javafx.concurrent.Task.class,java.util.function.Consumer.class,boolean.class);run.setAccessible(true);
                run.invoke(controller,task,(java.util.function.Consumer<String>)value -> applied.set(true),true);return null;
            });
            assertTrue(started.await(10,TimeUnit.SECONDS));
            onFx(() -> {
                assertEquals(0.25,((javafx.scene.control.ProgressBar)holder.get().getNamespace().get("operationProgress")).getProgress(),0.001);
                assertEquals("Revisando fila 2 de 5",((javafx.scene.control.Label)holder.get().getNamespace().get("operationLabel")).getText());
                invoke(holder.get().getController(),"cancelReading");
                assertTrue(((pos.controller.ProductImportController)holder.get().getController()).isBusy());return null;
            });
            release.countDown();
            for(int attempt=0;attempt<100 && onFx(() -> ((pos.controller.ProductImportController)holder.get().getController()).isBusy());attempt++) {Thread.sleep(10);}
            onFx(() -> {
                var loader=holder.get();var controller=loader.getController();assertFalse(applied.get());
                var field=controller.getClass().getDeclaredField("preview");field.setAccessible(true);assertSame(original,field.get(controller));
                assertFalse(((javafx.scene.control.Button)loader.getNamespace().get("importButton")).isDisabled());
                assertFalse(((javafx.scene.control.Button)loader.getNamespace().get("reloadButton")).isDisabled());
                assertFalse(((javafx.scene.control.ProgressBar)loader.getNamespace().get("operationProgress")).progressProperty().isBound());
                var read=controller.getClass().getDeclaredMethod("readFile",java.nio.file.Path.class);read.setAccessible(true);
                read.invoke(controller,java.nio.file.Path.of("target","missing-excel-"+System.nanoTime()+".xlsx"));return null;
            });
            for(int attempt=0;attempt<100 && onFx(() -> ((pos.controller.ProductImportController)holder.get().getController()).isBusy());attempt++) {Thread.sleep(10);}
            onFx(() -> {
                var loader=holder.get();var controller=loader.getController();assertFalse(((pos.controller.ProductImportController)controller).isBusy());
                var field=controller.getClass().getDeclaredField("preview");field.setAccessible(true);assertSame(original,field.get(controller));
                assertEquals("original.xlsx",((javafx.scene.control.Label)loader.getNamespace().get("fileLabel")).getText());return null;
            });
        } finally {release.countDown();}
    }

    @Test void keyboardSearchAndWorkspaceEscapeFollowVisibleContext() throws Exception {
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("products");var scene=stage.getScene();var shell=(javafx.scene.layout.BorderPane)scene.getRoot();
                var search=(javafx.scene.control.TextField)shell.lookup("#searchField");search.setText("Buscar este nombre");
                var shortcut=new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F,javafx.scene.input.KeyCombination.SHORTCUT_DOWN);
                assertNotNull(scene.getAccelerators().get(shortcut));scene.getAccelerators().get(shortcut).run();assertEquals(search.getText(),search.getSelectedText());
                App.setRoot("history");var ticket=(javafx.scene.control.TextField)scene.getRoot().lookup("#ticketSearchField");ticket.setText("Ticket inexistente");
                scene.getAccelerators().get(shortcut).run();assertEquals(ticket.getText(),ticket.getSelectedText());assertNotNull(ticket.getOnAction());
                ticket.fireEvent(new javafx.event.ActionEvent());
                App.setRoot("products");var catalogue=shell.getCenter();
                App.<pos.controller.ProductFormController>showProductTask("product-form","Nuevo producto",controller -> controller.configure(null));
                shell.resize(scene.getWidth(),scene.getHeight());shell.applyCss();shell.layout();
                var back=(javafx.scene.control.Button)shell.lookup("#backButton");assertTrue(back.isCancelButton());
                var escape=new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.ESCAPE);
                assertNotNull(scene.getAccelerators().get(escape));scene.getAccelerators().get(escape).run();assertSame(catalogue,shell.getCenter());
            } finally {stage.hide();}
            return null;
        });
    }

    @Test void catalogueTaskActionsStayInsideCompactWindows() throws Exception {
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("products");var shell=(javafx.scene.layout.BorderPane)stage.getScene().getRoot();
                for(String task:List.of("product-form","product-import","receipt-import")) {
                    App.<Object>showProductTask(task,task.equals("product-form") ? "Nuevo producto" : task.equals("product-import") ? "Importar Excel" : "Revisar ticket",controller -> {
                        if(controller instanceof pos.controller.ProductFormController form) {form.configure(null);}
                        if(controller instanceof pos.controller.ReceiptImportController) {
                            try {invoke(controller,"addRow");} catch(Exception exception) {throw new RuntimeException(exception);}
                        }
                    });
                    for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                        shell.resize(size[0],size[1]);shell.applyCss();shell.layout();
                        var action=shell.lookup(task.equals("product-import") ? "#importButton" : "#saveButton");assertNotNull(action,task);
                        var bounds=action.localToScene(action.getBoundsInLocal());
                        assertTrue(bounds.getMaxX()<=size[0]+1,task+" action exceeds width at "+size[0]+": "+bounds);
                        assertTrue(bounds.getMaxY()<=size[1]+1,task+" action exceeds height at "+size[1]+": "+bounds);
                        if(size[0]==1024) {saveSnapshot(shell,task+"-compact");}
                    }
                    if (task.equals("receipt-import")) {
                        // The populated layout intentionally has an unsaved manual row.
                        // Exercise the real discard confirmation rather than waiting for manual input in the test.
                        Platform.runLater(() -> {
                            for (var window:List.copyOf(javafx.stage.Window.getWindows())) {
                                if(window.getScene()!=null && window.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane) {
                                    pane.getButtonTypes().stream().filter(type -> type.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.OK_DONE)
                                            .findFirst().ifPresent(type -> ((javafx.scene.control.Button)pane.lookupButton(type)).fire());
                                }
                            }
                        });
                    }
                    App.setRoot("products");
                }
            } finally {stage.hide();}
            return null;
        });
    }

    private static Object receiptControl(Object controller,String name) throws Exception {
        var field=controller.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(controller);
    }

    @Test void receiptManualEntryShowsFullHeightEditorBesideTheList() throws Exception {
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("products");var shell=(javafx.scene.layout.BorderPane)stage.getScene().getRoot();
                var holder=new java.util.concurrent.atomic.AtomicReference<pos.controller.ReceiptImportController>();
                App.<pos.controller.ReceiptImportController>showProductTask("receipt-import","Revisar ticket",holder::set);
                var controller=holder.get();shell.resize(1180,720);shell.applyCss();shell.layout();
                assertTrue(((javafx.scene.control.ScrollPane)receiptControl(controller,"welcomePane")).isVisible());
                assertFalse(((javafx.scene.control.TabPane)receiptControl(controller,"workTabs")).isVisible());
                saveSnapshot(shell,"receipt-organized-start");
                invoke(controller,"addRow");shell.applyCss();shell.layout();
                var tabs=(javafx.scene.control.TabPane)receiptControl(controller,"workTabs");
                assertTrue(tabs.isVisible());assertEquals(1,tabs.getTabs().size(),"Do not show photo tools for manual entry without a photo");
                var editor=(javafx.scene.control.ScrollPane)receiptControl(controller,"editorScroll");
                var table=(javafx.scene.control.TableView<?>)receiptControl(controller,"draftTable");
                assertTrue(editor.isVisible());
                assertTrue(editor.localToScene(editor.getBoundsInLocal()).getMinX()>table.localToScene(table.getBoundsInLocal()).getMinX());
                assertTrue(editor.getHeight()>300,"The editor needs the full working height, not a small strip under the table");
                var includeLabel=shell.lookup("#includeLabel");assertNotNull(includeLabel);
                assertTrue(includeLabel.localToScene(includeLabel.getBoundsInLocal()).getMaxX()<=shell.getWidth(),"The inclusion label must remain readable inside the form");
                assertEquals("Producto sin nombre",table.getColumns().get(1).getCellData(0));
                assertFalse(((javafx.scene.layout.VBox)receiptControl(controller,"referenceBox")).isManaged());
                assertFalse(table.getColumns().get(3).isVisible(),"Manual entry should not display a nonexistent purchase cost");
                ((javafx.scene.control.TextField)receiptControl(controller,"nameEditor")).setText("Yogur manual "+System.nanoTime());
                @SuppressWarnings("unchecked") var categories=(javafx.scene.control.ComboBox<pos.model.Category>)receiptControl(controller,"categoryEditor");categories.getSelectionModel().selectFirst();
                @SuppressWarnings("unchecked") var mode=(javafx.scene.control.ComboBox<pos.model.SaleUnit>)receiptControl(controller,"modeEditor");mode.setValue(pos.model.SaleUnit.UNIT);
                ((javafx.scene.control.TextField)receiptControl(controller,"salePriceEditor")).setText("6000");
                ((javafx.scene.control.CheckBox)receiptControl(controller,"includeEditor")).setSelected(true);
                assertFalse(((javafx.scene.control.Button)receiptControl(controller,"saveButton")).isDisabled());
                saveSnapshot(shell,"receipt-organized-manual");
            } finally {stage.hide();}
            return null;
        });
    }

    @Test void switchingBetweenPhotoAndReviewKeepsProductCorrections() throws Exception {
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();var controller=loader.getController();
            var stage=new javafx.stage.Stage();stage.setScene(new javafx.scene.Scene(root,1000,650));
            var image=new java.awt.image.BufferedImage(180,260,java.awt.image.BufferedImage.TYPE_INT_RGB);
            var png=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",png);
            var scan=new pos.model.ReceiptScan("YOGUR",List.of(new pos.model.ReceiptCandidate("YOGUR","Yogur","Revisar")),png.toByteArray());
            var show=controller.getClass().getDeclaredMethod("showScan",pos.model.ReceiptScan.class);show.setAccessible(true);show.invoke(controller,scan);
            var tabs=(javafx.scene.control.TabPane)loader.getNamespace().get("workTabs");assertEquals(2,tabs.getTabs().size());
            var table=(javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable");
            assertNull(table.getSelectionModel().getSelectedItem());
            assertFalse(((javafx.scene.control.ScrollPane)loader.getNamespace().get("editorScroll")).isVisible());
            table.getSelectionModel().selectFirst();assertTrue(((javafx.scene.control.ScrollPane)loader.getNamespace().get("editorScroll")).isVisible());
            var name=(javafx.scene.control.TextField)loader.getNamespace().get("nameEditor");name.setText("Nombre corregido");
            var price=(javafx.scene.control.TextField)loader.getNamespace().get("salePriceEditor");price.setText("7500");
            tabs.getSelectionModel().select((javafx.scene.control.Tab)loader.getNamespace().get("photoTab"));
            tabs.getSelectionModel().select((javafx.scene.control.Tab)loader.getNamespace().get("reviewTab"));
            assertEquals("Nombre corregido",name.getText());assertEquals("7500",price.getText());
            stage.hide();return null;
        });
    }

    @Test void checkingReceiptRowOpensItsOwnEditor() throws Exception {
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();var controller=loader.getController();
            var set=controller.getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
            set.invoke(controller,List.of(new pos.model.ReceiptCandidate("FIRST","Primer producto","Revisar"),new pos.model.ReceiptCandidate("SECOND","Segundo producto","Revisar")));
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var stage=new javafx.stage.Stage();stage.setScene(scene);stage.show();
            try {
            root.applyCss();root.layout();
            var table=(javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable");
            var second=table.lookupAll(".table-row-cell").stream().filter(javafx.scene.control.TableRow.class::isInstance)
                    .map(javafx.scene.control.TableRow.class::cast).filter(row -> row.getIndex()==1 && !row.isEmpty()).findFirst().orElseThrow();
            table.getSelectionModel().selectFirst();
            assertEquals("Primer producto",((javafx.scene.control.TextField)loader.getNamespace().get("nameEditor")).getText());
            var first=table.lookupAll(".table-row-cell").stream().filter(javafx.scene.control.TableRow.class::isInstance)
                    .map(javafx.scene.control.TableRow.class::cast).filter(row -> row.getIndex()==0 && !row.isEmpty()).findFirst().orElseThrow();
            var firstCheck=(javafx.scene.control.CheckBox)first.lookup(".check-box");
            root.applyCss();root.layout();assertFalse(firstCheck.isSelected());
            var firstBox=(javafx.scene.layout.Region)firstCheck.lookup(".box");assertEquals(javafx.scene.paint.Color.WHITE,firstBox.getBackground().getFills().getLast().getFill());
            saveSnapshot(root,"receipt-checkbox-unchecked");
            var checkbox=(javafx.scene.control.CheckBox)second.lookup(".check-box");assertNotNull(checkbox);checkbox.fire();
            assertSame(table.getItems().get(1),table.getSelectionModel().getSelectedItem(),"Checking a row must open that product, not leave another product in the editor");
            assertEquals("Segundo producto",((javafx.scene.control.TextField)loader.getNamespace().get("nameEditor")).getText());
            var editor=(javafx.scene.control.CheckBox)loader.getNamespace().get("includeEditor");
            var counts=(javafx.scene.control.Label)loader.getNamespace().get("statusCountsLabel");
            var model=(javafx.beans.property.BooleanProperty)receiptControl(table.getItems().get(1),"selected");assertTrue(model.get());
            root.applyCss();root.layout();
            var box=(javafx.scene.layout.Region)checkbox.lookup(".box");assertEquals(javafx.scene.paint.Color.web("#246b9f"),box.getBackground().getFills().getLast().getFill());
            var mark=(javafx.scene.layout.Region)checkbox.lookup(".mark");assertEquals(javafx.scene.paint.Color.WHITE,mark.getBackground().getFills().getLast().getFill());
            saveSnapshot(root,"receipt-checkbox-state");
            assertTrue(checkbox.isSelected(),"One click must include the product");assertFalse(checkbox.isIndeterminate(),"Inclusion has only two states");
            assertTrue(editor.isSelected());assertTrue(counts.getText().startsWith("1 seleccionado"));
            checkbox.fire();assertFalse(checkbox.isSelected());assertFalse(editor.isSelected());assertTrue(counts.getText().startsWith("0 seleccionados"));
            editor.fire();assertTrue(checkbox.isSelected());assertTrue(model.get());assertTrue(counts.getText().startsWith("1 seleccionado"));
            checkbox.requestFocus();checkoutKey(checkbox,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.SPACE);checkoutKey(checkbox,javafx.scene.input.KeyEvent.KEY_RELEASED,javafx.scene.input.KeyCode.SPACE);
            assertFalse(checkbox.isSelected());assertFalse(model.get());assertFalse(editor.isSelected());
            editor.fire();assertTrue(checkbox.isSelected());
            table.getSelectionModel().selectFirst();assertFalse(editor.isSelected());table.getSelectionModel().select(1);assertTrue(editor.isSelected());
            return null;
            } finally {stage.hide();}
        });
    }


    @Test void confirmationStaysReadableAndWorkspaceHasNoDuplicateLoadingIndicator() throws Exception {
        var item=product("Confirmacion visual "+System.nanoTime());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("new-sale.fxml"));
            Parent root=loader.load();
            var controller=loader.getController();
            @SuppressWarnings("unchecked") var available=(javafx.scene.control.TableView<pos.model.Product>)loader.getNamespace().get("availableProductsTable");
            available.setItems(javafx.collections.FXCollections.observableArrayList(item));
            available.getSelectionModel().selectFirst();
            ((javafx.scene.control.TextField)loader.getNamespace().get("entryAmountField")).setText("2");
            invoke(controller,"addSelectedProduct");
            ((javafx.scene.control.TextField)loader.getNamespace().get("primaryTenderedField")).setText("10000");
            var scene=new javafx.scene.Scene(root,1180,720);
            scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var button=(javafx.scene.control.Button)loader.getNamespace().get("completeSaleButton");
            var split=(javafx.scene.control.CheckBox)loader.getNamespace().get("splitPaymentCheckBox");
            for(boolean divided:new boolean[]{false,true}) {
                split.setSelected(divided);
                for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();
                    assertTrue(button.getHeight()>=52,"Confirmation must not shrink and clip its label");
                    var label=new javafx.scene.text.Text(button.getText());label.setFont(button.getFont());
                    assertTrue(button.getHeight()-button.getInsets().getTop()-button.getInsets().getBottom()>=label.getLayoutBounds().getHeight());
                    assertTrue(button.localToScene(button.getBoundsInLocal()).getMaxY()<=size[1]);
                    if(size[0]==1024 && !divided) saveSnapshot(root,"new-sale-confirmation");
                }
            }
            var workspaceLoader=new FXMLLoader(App.class.getResource("product-workspace.fxml"));
            Parent workspace=workspaceLoader.load();
            var workspaceController=(pos.controller.ProductWorkspaceController)workspaceLoader.getController();
            workspaceController.configure("Revisar ticket",new javafx.scene.layout.Pane());
            workspaceController.setBusy(true);
            assertNull(workspace.lookup("#progress"));
            assertFalse(((javafx.scene.control.Label)workspaceLoader.getNamespace().get("taskStatus")).isVisible());
            assertTrue(((javafx.scene.control.Button)workspaceLoader.getNamespace().get("backButton")).isDisabled());
            assertFalse(((javafx.scene.control.Label)workspaceLoader.getNamespace().get("backHint")).isVisible());
            workspaceController.setBusy(false);
            assertFalse(((javafx.scene.control.Button)workspaceLoader.getNamespace().get("backButton")).isDisabled());
            return null;
        });
    }


    @Test void stockTaskKeepsOneWindowAndCatalogShowsAvailability() throws Exception {
        var item=product("Stock interfaz "+System.nanoTime());
        new pos.service.StockService(new pos.repository.StockRepository()).adjust(item.id(),item.saleUnit(),pos.model.StockOperation.INITIAL,12,"Conteo inicial");
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("products");
                var root=(javafx.scene.layout.BorderPane)stage.getScene().getRoot();
                @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)root.lookup("#productTable");
                var row=table.getItems().stream().filter(p -> p.id()==item.id()).findFirst().orElseThrow();table.getSelectionModel().select(row);
                var column=(javafx.scene.control.TableColumn<?,?>)table.getColumns().stream().filter(c -> c.getId().equals("stockColumn")).findFirst().orElseThrow();
                assertEquals("12 und.",column.getCellData(table.getItems().indexOf(row)));
                int windows=javafx.stage.Window.getWindows().size();
                table.getContextMenu().getItems().getFirst().fire();
                root.applyCss();root.layout();
                assertEquals(windows,javafx.stage.Window.getWindows().size());
                var amount=(javafx.scene.control.TextField)root.lookup("#amountField");
                var reason=(javafx.scene.control.TextField)root.lookup("#reasonField");
                var save=(javafx.scene.control.Button)root.lookup("#saveButton");
                assertTrue(save.isDisabled());
                @SuppressWarnings("unchecked") var operations=(javafx.scene.control.ComboBox<pos.model.StockOperation>)root.lookup("#operationBox");
                operations.getSelectionModel().clearSelection();assertTrue(save.isDisabled());
                operations.setValue(pos.model.StockOperation.ENTRY);
                amount.setText("3");reason.setText("Compra sin ticket");assertFalse(save.isDisabled());
                for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();
                    saveSnapshot(root,"stock-entry-"+size[0]); assertTrue(save.localToScene(save.getBoundsInLocal()).getMaxY()<=size[1]+1,"Stock action bounds at "+size[0]+"x"+size[1]+": "+save.localToScene(save.getBoundsInLocal()));
                    assertTrue(save.localToScene(save.getBoundsInLocal()).getMaxX()<=size[0]+1);
                    if(size[0]==1024) saveSnapshot(root,"stock-entry");
                }
                acceptNextConfirmation();save.fire();assertEquals(15L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                assertNotNull(root.lookup("#productTable"));assertNull(root.lookup("#amountField"));
                root.resize(1180,720);root.applyCss();root.layout();saveSnapshot(root,"products-stock");
            } finally {stage.hide();}
            return null;
        });
    }


    @Test void insufficientStockAllowsCancelOrExplicitSaleWithoutLosingCart() throws Exception {
        var item=product("Advertencia stock "+System.nanoTime());
        new pos.service.StockService(new pos.repository.StockRepository()).adjust(item.id(),item.saleUnit(),pos.model.StockOperation.INITIAL,0,"Conteo vacío");
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("new-sale");Parent root=stage.getScene().getRoot();root.applyCss();root.layout();
                @SuppressWarnings("unchecked") var available=(javafx.scene.control.TableView<pos.model.Product>)root.lookup("#availableProductsTable");
                var current=new pos.repository.ProductRepository().findById(item.id());
                available.setItems(javafx.collections.FXCollections.observableArrayList(current));available.getSelectionModel().selectFirst();
                ((javafx.scene.control.TextField)root.lookup("#entryAmountField")).setText("1");
                var views=App.class.getDeclaredField("views");views.setAccessible(true);
                var view=((java.util.Map<?,?>)views.get(null)).get("new-sale");
                var accessor=view.getClass().getDeclaredMethod("controller");accessor.setAccessible(true);var controller=accessor.invoke(view);
                invoke(controller,"addSelectedProduct");
                assertTrue(((javafx.scene.control.Label)root.lookup("#stockWarningLabel")).isVisible());
                ((javafx.scene.control.TextField)receiptControl(controller,"primaryTenderedField")).setText("5000");
                var confirm=(javafx.scene.control.Button)receiptControl(controller,"completeSaleButton");
                confirm.fire();
                var review=(javafx.scene.control.ScrollPane)receiptControl(controller,"checkoutReviewPane");
                assertTrue(review.isVisible());
                checkoutKey(review,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
                var cart=(javafx.scene.control.TableView<?>)receiptControl(controller,"cartTable");
                assertEquals(1,cart.getItems().size());assertEquals(0L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                saveSnapshot(root,"new-sale-stock-warning");
                confirm.fire();assertTrue(review.isVisible());confirm.fire();
                assertEquals(-1L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                assertTrue(cart.getItems().isEmpty());
            } finally {stage.hide();}
            return null;
        });
    }


    @Test void saleSelectionAndChangeAreVisibleWithoutConfirmingOnEnter() throws Exception {
        var initial=product("Producto completo para selección "+System.nanoTime());
        var products=new pos.service.ProductService(new pos.repository.ProductRepository(),new pos.repository.CategoryRepository());
        products.updateProduct(new pos.model.Product(initial.id(),initial.categoryId(),initial.name(),initial.saleUnit(),new java.math.BigDecimal("53000"),null,true));
        var item=new pos.repository.ProductRepository().findById(initial.id());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("new-sale.fxml"));Parent root=loader.load();var controller=loader.getController();
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)loader.getNamespace().get("availableProductsTable");
            table.setItems(javafx.collections.FXCollections.observableArrayList(item));table.getSelectionModel().selectFirst();
            var selected=(javafx.scene.control.Label)loader.getNamespace().get("selectedProductLabel");
            assertTrue(selected.isVisible());assertTrue(selected.getText().contains(item.name()));
            ((javafx.scene.control.TextField)loader.getNamespace().get("entryAmountField")).setText("1");invoke(controller,"addSelectedProduct");
            var received=(javafx.scene.control.TextField)loader.getNamespace().get("primaryTenderedField");
            var amount=(javafx.scene.control.Label)loader.getNamespace().get("changeAmountLabel");
            var caption=(javafx.scene.control.Label)loader.getNamespace().get("changeCaption");
            var box=(javafx.scene.layout.VBox)loader.getNamespace().get("changeBox");
            assertFalse(box.isVisible());assertEquals("—",amount.getText());
            received.setText("55000");assertTrue(amount.getText().contains("2.000"));assertEquals("Vuelto a entregar",caption.getText());
            received.fireEvent(new javafx.event.ActionEvent());
            assertEquals(1,((javafx.scene.control.TableView<?>)loader.getNamespace().get("cartTable")).getItems().size(),"Enter reviews change; it must not save the sale");
            root.applyCss();root.layout();
            var row=table.lookupAll(".table-row-cell").stream().filter(javafx.scene.control.TableRow.class::isInstance).map(javafx.scene.control.TableRow.class::cast).filter(r -> r.getIndex()==0).findFirst().orElseThrow();
            assertEquals(javafx.scene.paint.Color.web("#246b9f"),row.getBackground().getFills().getFirst().getFill());
            saveSnapshot(root,"sale-selected-and-change");
            received.setText("50000");assertEquals("Falta recibir",caption.getText());assertTrue(amount.getText().contains("3.000"));
            received.setText("53000");assertTrue(amount.getText().startsWith("0"));
            var split=(javafx.scene.control.CheckBox)loader.getNamespace().get("splitPaymentCheckBox");split.setSelected(true);
            assertEquals("Revisa el pago dividido",caption.getText());
            ((javafx.scene.control.TextField)loader.getNamespace().get("secondaryAmountField")).setText("10000");
            received.setText("45000");assertTrue(amount.getText().contains("2.000"));
            @SuppressWarnings("unchecked") var primary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)loader.getNamespace().get("primaryPaymentMethod");
            @SuppressWarnings("unchecked") var secondary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)loader.getNamespace().get("secondaryPaymentMethod");
            primary.setValue(pos.model.PaymentMethod.CARD);secondary.setValue(pos.model.PaymentMethod.CASH);
            ((javafx.scene.control.TextField)loader.getNamespace().get("secondaryTenderedField")).setText("12000");assertTrue(amount.getText().contains("2.000"));
            split.setSelected(false);assertFalse(box.isVisible());assertFalse(box.isManaged());
            primary.setValue(pos.model.PaymentMethod.CASH);received.setText("55000");
            for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                root.resize(size[0],size[1]);root.applyCss();root.layout();
                assertTrue(box.localToScene(box.getBoundsInLocal()).getMaxY()<=size[1]+1);
                var confirm=(javafx.scene.control.Button)loader.getNamespace().get("completeSaleButton");
                assertTrue(confirm.localToScene(confirm.getBoundsInLocal()).getMaxY()<=size[1]+1);assertTrue(confirm.getHeight()>=52);
            }
            return null;
        });
    }


    private static void checkoutKey(javafx.scene.Node node, javafx.event.EventType<javafx.scene.input.KeyEvent> type, javafx.scene.input.KeyCode code) {
        javafx.event.Event.fireEvent(node,new javafx.scene.input.KeyEvent(type,"","",code,false,false,false,false));
    }
    private static void pressEnter(javafx.scene.Node node) {checkoutKey(node,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ENTER);}
    private static void releaseEnter(javafx.scene.Node node) {checkoutKey(node,javafx.scene.input.KeyEvent.KEY_RELEASED,javafx.scene.input.KeyCode.ENTER);}
    private static long saleCount() throws Exception {
        try(var connection=DatabaseManager.getConnection();var query=connection.createStatement();var result=query.executeQuery("SELECT COUNT(*) FROM sale")) {result.next();return result.getLong(1);}
    }
    private static void attachSaleToApp(javafx.scene.Scene scene,Object controller) throws Exception {
        var sceneField=App.class.getDeclaredField("scene");sceneField.setAccessible(true);sceneField.set(null,scene);
        var current=App.class.getDeclaredField("currentScreen");current.setAccessible(true);current.set(null,"new-sale");
        var viewsField=App.class.getDeclaredField("views");viewsField.setAccessible(true);
        @SuppressWarnings("unchecked") var views=(java.util.Map<String,Object>)viewsField.get(null);views.clear();
        var viewClass=Class.forName("pos.App$View");var constructor=viewClass.getDeclaredConstructor(Parent.class,Object.class);constructor.setAccessible(true);
        views.put("new-sale",constructor.newInstance(scene.getRoot(),controller));
    }
    private static FXMLLoader checkoutLoader(pos.model.Product item) throws Exception {
        var loader=new FXMLLoader(App.class.getResource("new-sale.fxml"));Parent root=loader.load();
        var scene=new javafx.scene.Scene(root,1180,720);attachSaleToApp(scene,loader.getController());scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
        @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)loader.getNamespace().get("availableProductsTable");
        table.setItems(javafx.collections.FXCollections.observableArrayList(item));table.getSelectionModel().selectFirst();
        ((javafx.scene.control.TextField)loader.getNamespace().get("entryAmountField")).setText("1");invoke(loader.getController(),"addSelectedProduct");
        root.applyCss();root.layout();return loader;
    }

    @Test void checkoutRejectsMissingCashAndIncompleteSplitBeforeReview() throws Exception {
        var item=product("Cobro incompleto "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(item);var namespace=loader.getNamespace();
            var cash=(javafx.scene.control.TextField)namespace.get("primaryTenderedField");
            var review=(javafx.scene.control.ScrollPane)namespace.get("checkoutReviewPane");
            var button=(javafx.scene.control.Button)namespace.get("completeSaleButton");
            long before=saleCount();
            for(String amount:List.of("","4999")) {
                cash.setText(amount);assertTrue(button.isDisabled());pressEnter(cash);releaseEnter(cash);
                assertFalse(review.isVisible());assertEquals(before,saleCount());
            }
            cash.setText("5000");((javafx.scene.control.CheckBox)namespace.get("splitPaymentCheckBox")).setSelected(true);
            var secondAmount=(javafx.scene.control.TextField)namespace.get("secondaryAmountField");
            for(String amount:List.of("","0","5000","6000")) {
                secondAmount.setText(amount);pressEnter(secondAmount);releaseEnter(secondAmount);
                assertFalse(review.isVisible());assertTrue(button.isDisabled());assertEquals(before,saleCount());
            }
            secondAmount.setText("2000");cash.setText("2999");pressEnter(cash);releaseEnter(cash);assertFalse(review.isVisible());
            cash.setText("3000");pressEnter(cash);releaseEnter(review);assertTrue(review.isVisible());
            checkoutKey(review,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);assertFalse(review.isVisible());
            @SuppressWarnings("unchecked") var primary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)namespace.get("primaryPaymentMethod");
            @SuppressWarnings("unchecked") var secondary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)namespace.get("secondaryPaymentMethod");
            primary.setValue(pos.model.PaymentMethod.CARD);secondary.setValue(pos.model.PaymentMethod.CASH);
            var secondCash=(javafx.scene.control.TextField)namespace.get("secondaryTenderedField");
            secondCash.setText("1999");pressEnter(secondCash);releaseEnter(secondCash);assertFalse(review.isVisible());
            secondCash.setText("2000");pressEnter(secondCash);releaseEnter(review);assertTrue(review.isVisible());
            secondary.setValue(pos.model.PaymentMethod.CARD);assertFalse(review.isVisible());assertTrue(button.isDisabled());
            pressEnter(secondAmount);releaseEnter(secondAmount);assertFalse(review.isVisible());assertEquals(before,saleCount());
            return null;
        });
    }

    @Test void twoSeparateEnterPressesSaveOnceAndOpenTicketAutomatically() throws Exception {
        var initial=product("Dos Enter "+System.nanoTime());
        new pos.service.StockService(new pos.repository.StockRepository()).adjust(initial.id(),initial.saleUnit(),pos.model.StockOperation.INITIAL,2,"Conteo");
        var item=new pos.repository.ProductRepository().findById(initial.id());
        var stageHolder=new java.util.concurrent.atomic.AtomicReference<javafx.stage.Stage>();
        try {
            onFx(() -> {
                var stage=new javafx.stage.Stage();stageHolder.set(stage);new App().start(stage);App.setRoot("new-sale");
                Parent root=stage.getScene().getRoot();root.applyCss();root.layout();
                @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)root.lookup("#availableProductsTable");
                table.setItems(javafx.collections.FXCollections.observableArrayList(item));table.getSelectionModel().selectFirst();
                ((javafx.scene.control.TextField)root.lookup("#entryAmountField")).setText("1");
                var views=App.class.getDeclaredField("views");views.setAccessible(true);var view=((java.util.Map<?,?>)views.get(null)).get("new-sale");
                var accessor=view.getClass().getDeclaredMethod("controller");accessor.setAccessible(true);var controller=accessor.invoke(view);
                invoke(controller,"addSelectedProduct");
                var cash=(javafx.scene.control.TextField)receiptControl(controller,"primaryTenderedField");cash.setText("6000");
                var review=(javafx.scene.control.ScrollPane)receiptControl(controller,"checkoutReviewPane");long before=saleCount();
                ((javafx.scene.control.Button)receiptControl(controller,"saleHelpButton")).fire();
                assertTrue(((javafx.scene.Node)receiptControl(controller,"keyboardHelpLabel")).isVisible());
                pressEnter(cash);assertTrue(review.isVisible());assertEquals(before,saleCount());
                pressEnter(review);pressEnter(review);assertEquals(before,saleCount(),"Holding Enter must never become the confirming press");
                releaseEnter(review);
                for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();
                    var confirm=(javafx.scene.control.Button)receiptControl(controller,"completeSaleButton");
                    assertTrue(confirm.localToScene(confirm.getBoundsInLocal()).getMaxY()<=size[1]+1);
                    assertTrue(confirm.localToScene(confirm.getBoundsInLocal()).getMaxX()<=size[0]+1);
                    assertTrue(confirm.getHeight()>=52);
                }
                root.resize(1180,720);root.applyCss();root.layout();saveSnapshot(root,"checkout-review-enter");
                pressEnter(review);assertEquals(before+1,saleCount());assertEquals(1L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                assertNotSame(root,stage.getScene().getRoot(),"Saved sale must open its ticket automatically");
                var preview=stage.getScene().getRoot();preview.applyCss();preview.layout();
                assertNotNull(preview.lookup("#ticketTotalLabel"));
                saveSnapshot(preview,"automatic-ticket-preview");
                var lines=(javafx.scene.layout.VBox)preview.lookup("#ticketLinesContainer");
                var line=(javafx.scene.layout.VBox)lines.getChildren().getFirst();
                var amounts=(javafx.scene.layout.HBox)line.getChildren().get(1);
                assertEquals("1 und.",((javafx.scene.control.Label)amounts.getChildren().getFirst()).getText());
                
                checkoutKey(preview,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
                assertSame(root,stage.getScene().getRoot(),"Escape leaves the ticket without another sale");
                assertFalse(((javafx.scene.Node)receiptControl(controller,"keyboardHelpLabel")).isVisible());
                assertTrue(((javafx.scene.control.Button)receiptControl(controller,"lastTicketButton")).isVisible());
                var cart=(javafx.scene.control.TableView<?>)receiptControl(controller,"cartTable");assertTrue(cart.getItems().isEmpty());
                pressEnter(cash);releaseEnter(cash);pressEnter(cash);releaseEnter(cash);assertEquals(before+1,saleCount());
                assertTrue(((javafx.scene.control.Button)receiptControl(controller,"completeSaleButton")).isDisabled());
                return null;
            });
            onFx(() -> {
                var scene=stageHolder.get().getScene();
                assertSame(scene.getRoot().lookup("#productSearchField"),scene.getFocusOwner());
                var root=scene.getRoot();((javafx.scene.control.Button)root.lookup("#lastTicketButton")).fire();
                assertNotSame(root,scene.getRoot());App.returnFromTicketPreview();assertSame(root,scene.getRoot());return null;
            });
        } finally {onFx(() -> {if(stageHolder.get()!=null)stageHolder.get().hide();return null;});}
    }

    @Test void changingPaymentOrCartRevokesReviewAndEscapePreservesData() throws Exception {
        var item=product("Corregir cobro "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(item);var namespace=loader.getNamespace();
            var cash=(javafx.scene.control.TextField)namespace.get("primaryTenderedField");cash.setText("6000");
            var review=(javafx.scene.control.ScrollPane)namespace.get("checkoutReviewPane");
            long before=saleCount();pressEnter(cash);releaseEnter(review);assertTrue(review.isVisible());
            checkoutKey(review,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
            assertFalse(review.isVisible());assertEquals("6000",cash.getText());
            pressEnter(cash);releaseEnter(review);cash.setText("7000");assertFalse(review.isVisible());
            pressEnter(cash);releaseEnter(review);assertTrue(review.isVisible());
            ((javafx.scene.control.TextField)namespace.get("entryAmountField")).setText("1");invoke(loader.getController(),"addSelectedProduct");
            assertFalse(review.isVisible());pressEnter(cash);releaseEnter(cash);assertFalse(review.isVisible(),"The changed total now exceeds received cash");
            assertEquals(before,saleCount());return null;
        });
    }

    @Test void failedCheckoutKeepsCartAndRequiresAnewReviewBeforeRetry() throws Exception {
        var item=product("Fallo de cobro "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(item);var namespace=loader.getNamespace();
            var cash=(javafx.scene.control.TextField)namespace.get("primaryTenderedField");cash.setText("5000");
            var review=(javafx.scene.control.ScrollPane)namespace.get("checkoutReviewPane");long before=saleCount();
            pressEnter(cash);releaseEnter(review);
            try(var connection=DatabaseManager.getConnection();var query=connection.createStatement()) {query.execute("CREATE TRIGGER checkout_failure BEFORE INSERT ON sale BEGIN SELECT RAISE(ABORT,'forced checkout failure'); END");}
            try {pressEnter(review);releaseEnter(cash);}
            finally {try(var connection=DatabaseManager.getConnection();var query=connection.createStatement()) {query.execute("DROP TRIGGER checkout_failure");}}
            assertEquals(before,saleCount());assertFalse(review.isVisible());
            assertEquals(1,((javafx.scene.control.TableView<?>)namespace.get("cartTable")).getItems().size());assertEquals("5000",cash.getText());
            pressEnter(cash);releaseEnter(review);assertTrue(review.isVisible());assertEquals(before,saleCount());
            pressEnter(review);releaseEnter(cash);assertEquals(before+1,saleCount());
            assertEquals("",((javafx.scene.control.Label)namespace.get("feedbackLabel")).getText());
            return null;
        });
    }

    @Test void cataloguePriceChangeBetweenPressesRequiresCorrection() throws Exception {
        var item=product("Precio al cobrar "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(item);var namespace=loader.getNamespace();
            var cash=(javafx.scene.control.TextField)namespace.get("primaryTenderedField");cash.setText("5000");
            var review=(javafx.scene.control.ScrollPane)namespace.get("checkoutReviewPane");long before=saleCount();
            pressEnter(cash);releaseEnter(review);
            new pos.service.ProductService(new pos.repository.ProductRepository(),new pos.repository.CategoryRepository()).updateProduct(
                    new pos.model.Product(item.id(),item.categoryId(),item.name(),item.saleUnit(),new java.math.BigDecimal("6000"),null,true));
            pressEnter(review);releaseEnter(cash);assertEquals(before,saleCount());assertFalse(review.isVisible());
            assertTrue(((javafx.scene.control.Button)namespace.get("completeSaleButton")).isDisabled());
            return null;
        });
    }


    @Test void cashlessCheckoutShowsStockWarningAndAllowsExplicitNegativeSale() throws Exception {
        var initial=product("Tarjeta con faltante "+System.nanoTime());
        new pos.service.StockService(new pos.repository.StockRepository()).adjust(initial.id(),initial.saleUnit(),pos.model.StockOperation.INITIAL,0,"Sin unidades");
        var item=new pos.repository.ProductRepository().findById(initial.id());
        onFx(() -> {
            var loader=checkoutLoader(item);var namespace=loader.getNamespace();
            @SuppressWarnings("unchecked") var method=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)namespace.get("primaryPaymentMethod");
            method.setValue(pos.model.PaymentMethod.CARD);
            var button=(javafx.scene.control.Button)namespace.get("completeSaleButton");
            var review=(javafx.scene.control.ScrollPane)namespace.get("checkoutReviewPane");
            long before=saleCount();int windows=javafx.stage.Window.getWindows().size();
            assertFalse(button.isDisabled());pressEnter(button);releaseEnter(review);
            assertTrue(review.isVisible());assertEquals(before,saleCount());
            assertTrue(((javafx.scene.control.Label)namespace.get("reviewStockLabel")).isVisible());
            assertTrue(button.getText().contains("faltante"));
            assertFalse(((javafx.scene.layout.VBox)namespace.get("changeBox")).isVisible());
            pressEnter(review);releaseEnter(button);
            assertEquals(before+1,saleCount());assertEquals(-1L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
            assertEquals(windows,javafx.stage.Window.getWindows().size(),"Stock consent is in the review, without an extra work window");
            return null;
        });
    }


    private record KeyboardSale(FXMLLoader loader,javafx.stage.Stage stage) {
        Object control(String name) {return loader.getNamespace().get(name);}
        javafx.scene.Scene scene() {return stage.getScene();}
    }
    private static KeyboardSale keyboardSale(pos.service.ProductService service) throws Exception {
        var loader=new FXMLLoader(App.class.getResource("new-sale.fxml"));
        loader.setControllerFactory(type -> new pos.controller.NewSaleController(service));
        Parent root=loader.load();var scene=new javafx.scene.Scene(root,1180,720);attachSaleToApp(scene,loader.getController());
        scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());pos.ui.ScreenShortcuts.install(scene);
        var stage=new javafx.stage.Stage();stage.setScene(scene);stage.show();stage.requestFocus();
        ((javafx.scene.control.TextField)loader.getNamespace().get("productSearchField")).requestFocus();
        return new KeyboardSale(loader,stage);
    }
    private static void awaitFx(java.util.concurrent.Callable<Boolean> condition) throws Exception {
        long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(8);
        while(System.nanoTime()<deadline) {if(onFx(condition)) return;Thread.sleep(20);}
        assertTrue(onFx(condition),"The asynchronous UI state did not arrive");
    }
    private static pos.service.ProductService productService() {
        return new pos.service.ProductService(new pos.repository.ProductRepository(),new pos.repository.CategoryRepository());
    }

    @Test void keyboardSearchArrowsQuantityAndF4CompleteSaleWithoutMouse() throws Exception {
        String prefix="KBD "+System.nanoTime();var first=product(prefix+" A");var second=product(prefix+" B");
        var ui=onFx(() -> keyboardSale(productService()));
        try {
            var search=(javafx.scene.control.TextField)ui.control("productSearchField");
            @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)ui.control("availableProductsTable");
            var quantity=(javafx.scene.control.TextField)ui.control("entryAmountField");
            awaitFx(search::isFocused);
            onFx(() -> {
                checkoutKey(search,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);
                assertSame(search,ui.scene().getFocusOwner());assertFalse(((javafx.scene.control.ScrollPane)ui.control("checkoutReviewPane")).isVisible());
                search.setText(prefix);pressEnter(search);releaseEnter(search);return null;
            });
            awaitFx(() -> table.getItems().size()==2 && ui.scene().getFocusOwner()==table);
            onFx(() -> {
                assertEquals(first.id(),table.getSelectionModel().getSelectedItem().id());
                checkoutKey(table,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.DOWN);
                checkoutKey(table,javafx.scene.input.KeyEvent.KEY_RELEASED,javafx.scene.input.KeyCode.DOWN);
                assertEquals(second.id(),table.getSelectionModel().getSelectedItem().id());assertSame(table,ui.scene().getFocusOwner());
                pressEnter(table);releaseEnter(quantity);assertSame(quantity,ui.scene().getFocusOwner());assertEquals("1",quantity.getSelectedText());
                quantity.setText("2");pressEnter(quantity);pressEnter(search);
                var cart=(javafx.scene.control.TableView<?>)ui.control("cartTable");assertEquals(1,cart.getItems().size());assertEquals("2 und.",cart.getColumns().get(1).getCellData(0));
                releaseEnter(search);assertSame(search,ui.scene().getFocusOwner());assertEquals("",search.getText());
                checkoutKey(search,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);
                var cash=(javafx.scene.control.TextField)ui.control("primaryTenderedField");assertSame(cash,ui.scene().getFocusOwner());
                cash.setText("10000");long before=saleCount();pressEnter(cash);
                var review=(javafx.scene.control.ScrollPane)ui.control("checkoutReviewPane");releaseEnter(review);assertTrue(review.isVisible());
                checkoutKey(review,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);assertEquals(before,saleCount());assertTrue(review.isVisible());
                ui.scene().getRoot().applyCss();ui.scene().getRoot().layout();saveSnapshot(ui.scene().getRoot(),"keyboard-sale-review");
                pressEnter(review);releaseEnter(search);assertEquals(before+1,saleCount());assertTrue(cart.getItems().isEmpty());
                assertNull(ui.scene().getRoot().lookup("#productSearchField"));
                App.returnFromTicketPreview();return null;
            });
            awaitFx(() -> ui.scene().getFocusOwner()==search);
        } finally {onFx(() -> {ui.stage().hide();return null;});}
    }

    @Test void singleWeightResultRequiresGramsAndF4FocusesIncompletePayment() throws Exception {
        String name="Peso teclado "+System.nanoTime();long category=new pos.repository.CategoryRepository().findAllActive().getFirst().id();
        var item=productService().createProduct(new pos.model.Product(0,category,name,pos.model.SaleUnit.WEIGHT,null,new java.math.BigDecimal("20000"),true));
        var ui=onFx(() -> keyboardSale(productService()));
        try {
            var search=(javafx.scene.control.TextField)ui.control("productSearchField");var quantity=(javafx.scene.control.TextField)ui.control("entryAmountField");
            awaitFx(search::isFocused);
            onFx(() -> {search.setText(name);pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> ui.scene().getFocusOwner()==quantity);
            onFx(() -> {
                assertEquals("",quantity.getText());assertEquals("Peso en gramos *",((javafx.scene.control.Label)ui.control("entryAmountLabel")).getText());
                quantity.setText("0");pressEnter(quantity);releaseEnter(quantity);assertSame(quantity,ui.scene().getFocusOwner());
                var cart=(javafx.scene.control.TableView<?>)ui.control("cartTable");assertTrue(cart.getItems().isEmpty());
                quantity.setText("250");pressEnter(quantity);releaseEnter(search);assertEquals(1,cart.getItems().size());assertEquals("250 g",cart.getColumns().get(1).getCellData(0));
                ((javafx.scene.control.CheckBox)ui.control("splitPaymentCheckBox")).setSelected(true);
                checkoutKey(search,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);
                var secondAmount=(javafx.scene.control.TextField)ui.control("secondaryAmountField");assertSame(secondAmount,ui.scene().getFocusOwner());
                secondAmount.setText("1000");checkoutKey(secondAmount,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);
                assertSame(ui.control("primaryTenderedField"),ui.scene().getFocusOwner());
                @SuppressWarnings("unchecked") var primary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)ui.control("primaryPaymentMethod");
                @SuppressWarnings("unchecked") var secondary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)ui.control("secondaryPaymentMethod");
                primary.setValue(pos.model.PaymentMethod.CARD);secondary.setValue(pos.model.PaymentMethod.CASH);
                checkoutKey(secondAmount,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);assertSame(ui.control("secondaryTenderedField"),ui.scene().getFocusOwner());
                secondary.setValue(pos.model.PaymentMethod.CARD);checkoutKey(secondAmount,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);assertSame(secondary,ui.scene().getFocusOwner());
                ((javafx.scene.control.CheckBox)ui.control("splitPaymentCheckBox")).setSelected(false);
                checkoutKey(secondary,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);assertSame(ui.control("completeSaleButton"),ui.scene().getFocusOwner());
                assertFalse(((javafx.scene.control.ScrollPane)ui.control("checkoutReviewPane")).isVisible());return null;
            });
        } finally {onFx(() -> {ui.stage().hide();return null;});}
    }

    @Test void pendingSearchNeverSelectsOldRowsOrStealsFocusAndCanRetryErrors() throws Exception {
        var old=product("Anterior "+System.nanoTime());var current=product("Actual "+System.nanoTime());
        var entered=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);var exited=new java.util.concurrent.CountDownLatch(1);
        var failOnce=new java.util.concurrent.atomic.AtomicBoolean(true);
        var pauseEntered=new java.util.concurrent.CountDownLatch(1);var pauseRelease=new java.util.concurrent.CountDownLatch(1);
        var service=new pos.service.ProductService(new pos.repository.ProductRepository(),new pos.repository.CategoryRepository()) {
            @Override public List<pos.model.Product> searchActiveProducts(String query) {
                if(query.equals("slow")) {
                    entered.countDown();boolean done=false;
                    while(!done) {try {release.await();done=true;}catch(InterruptedException ignored) { /* Simulate a driver that finishes despite cancellation. */ }}
                    exited.countDown();return List.of(old);
                }
                if(query.equals("pause")) {
                    pauseEntered.countDown();boolean done=false;
                    while(!done) {try {pauseRelease.await();done=true;}catch(InterruptedException ignored) { }}
                    return List.of(current);
                }
                if(query.equals("fail") && failOnce.getAndSet(false)) throw new pos.repository.RepositoryException("Fallo de búsqueda de prueba");
                return query.equals("empty")?List.of():query.equals("latest") || query.equals("fail")?List.of(current):List.of(old);
            }
        };
        var ui=onFx(() -> keyboardSale(service));
        try {
            var search=(javafx.scene.control.TextField)ui.control("productSearchField");
            @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)ui.control("availableProductsTable");
            awaitFx(search::isFocused);
            onFx(() -> {search.setText("old");pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> table.getItems().size()==1 && ui.scene().getFocusOwner()==ui.control("entryAmountField"));
            onFx(() -> {search.requestFocus();search.setText("slow");pressEnter(search);releaseEnter(search);assertTrue(table.getItems().isEmpty());assertNull(table.getSelectionModel().getSelectedItem());return null;});
            assertTrue(entered.await(5,java.util.concurrent.TimeUnit.SECONDS));
            onFx(() -> {search.setText("latest");pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> table.getItems().size()==1 && table.getItems().getFirst().id()==current.id());
            release.countDown();assertTrue(exited.await(5,java.util.concurrent.TimeUnit.SECONDS));
            onFx(() -> {assertEquals(current.id(),table.getItems().getFirst().id());search.requestFocus();search.setText("pause");pressEnter(search);releaseEnter(search);return null;});
            assertTrue(pauseEntered.await(5,java.util.concurrent.TimeUnit.SECONDS));
            onFx(() -> {((javafx.scene.control.TextField)ui.control("primaryTenderedField")).requestFocus();return null;});
            pauseRelease.countDown();awaitFx(() -> table.getItems().size()==1);
            onFx(() -> {
                assertSame(ui.control("primaryTenderedField"),ui.scene().getFocusOwner(),"A late search must not pull the cashier back out of payment");
                assertNull(table.getSelectionModel().getSelectedItem());
                search.requestFocus();search.setText("fail");pressEnter(search);releaseEnter(search);return null;
            });
            awaitFx(() -> ((javafx.scene.control.Label)ui.control("productSearchPlaceholder")).getText().contains("reintentar"));
            onFx(() -> {assertTrue(table.getItems().isEmpty());assertSame(search,ui.scene().getFocusOwner());pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> table.getItems().size()==1 && ui.scene().getFocusOwner()==ui.control("entryAmountField"));
            onFx(() -> {search.requestFocus();search.setText("empty");pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> ((javafx.scene.control.Label)ui.control("productSearchPlaceholder")).getText().contains("No se encontraron"));
            onFx(() -> {assertTrue(table.getItems().isEmpty());assertSame(search,ui.scene().getFocusOwner());return null;});
        } finally {release.countDown();pauseRelease.countDown();onFx(() -> {ui.stage().hide();return null;});}
    }


    @Test void saleKeepsOptionalTextHiddenAndShowsErrorsOnlyWhereTheyBelong() throws Exception {
        var first=product("Yogur natural familiar sin azúcar "+System.nanoTime());
        var second=product("Galletas integrales con avena y semillas "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(first);var controls=loader.getNamespace();Parent root=((javafx.scene.control.TextField)controls.get("productSearchField")).getScene().getRoot();
            var help=(javafx.scene.layout.VBox)controls.get("keyboardHelpLabel");
            var hint=(javafx.scene.control.Label)controls.get("checkoutHintLabel");
            var feedback=(javafx.scene.control.Label)controls.get("feedbackLabel");
            var entryError=(javafx.scene.control.Label)controls.get("entryFeedbackLabel");
            var quantity=(javafx.scene.control.TextField)controls.get("entryAmountField");
            assertFalse(help.isVisible());assertFalse(help.isManaged());assertFalse(hint.isVisible());assertFalse(feedback.isVisible());
            assertFalse(((javafx.scene.control.Label)controls.get("primaryPaymentSummary")).isVisible());
            assertFalse(((javafx.scene.layout.VBox)controls.get("changeBox")).isVisible());
            int windows=javafx.stage.Window.getWindows().size();
            var helpButton=(javafx.scene.control.Button)controls.get("saleHelpButton");helpButton.fire();assertTrue(help.isVisible());assertTrue(help.isManaged());
            assertEquals(windows,javafx.stage.Window.getWindows().size());
            root.resize(1180,720);root.applyCss();root.layout();saveSnapshot(root,"sale-shortcuts-expanded");
            assertEquals("Ocultar atajos",helpButton.getText());
            assertFalse(((javafx.scene.Node)controls.get("availableProductsTable")).isManaged());
            root.resize(900,560);root.applyCss();root.layout();saveSnapshot(root,"sale-shortcuts-compact");
            assertTrue(help.localToScene(help.getBoundsInLocal()).getMaxY() <= root.getScene().getHeight());
            for(var row:help.getChildren()) for(var child:((javafx.scene.layout.HBox)row).getChildren()) {
                var label=(javafx.scene.control.Label)child;
                assertTrue(label.getHeight()+1 >= label.prefHeight(label.getWidth()),"Shortcut text must not be vertically clipped");
            }
            root.resize(1180,720);root.applyCss();root.layout();
            helpButton.fire();assertFalse(help.isVisible());assertEquals("Atajos",helpButton.getText());
            assertTrue(((javafx.scene.Node)controls.get("availableProductsTable")).isManaged());
            quantity.setText("0");invoke(loader.getController(),"addSelectedProduct");assertTrue(entryError.isVisible());assertFalse(feedback.isVisible());
            quantity.setText("2");assertFalse(entryError.isVisible());
            @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)controls.get("availableProductsTable");
            table.setItems(javafx.collections.FXCollections.observableArrayList(second));table.getSelectionModel().selectFirst();quantity.setText("2");invoke(loader.getController(),"addSelectedProduct");
            assertFalse(entryError.isVisible());assertFalse(feedback.isVisible());
            var cash=(javafx.scene.control.TextField)controls.get("primaryTenderedField");cash.setText("14000");
            var change=(javafx.scene.layout.VBox)controls.get("changeBox");assertTrue(change.isVisible());
            assertEquals("Falta recibir",((javafx.scene.control.Label)controls.get("changeCaption")).getText());
            assertTrue(((javafx.scene.control.Label)controls.get("changeAmountLabel")).getText().contains("1.000"));
            pressEnter(cash);releaseEnter(cash);assertFalse(hint.isVisible(),"Do not repeat the shortage already shown in the amount box");assertFalse(feedback.isVisible());
            cash.setText("20000");assertFalse(hint.isVisible());
            assertTrue(((javafx.scene.control.Label)controls.get("changeAmountLabel")).getText().contains("5.000"));
            root.resize(1180,720);root.applyCss();root.layout();saveSnapshot(root,"sale-quiet-payment");
            pressEnter(cash);releaseEnter(cash);
            var review=(javafx.scene.control.TableView<?>)controls.get("reviewTable");assertEquals(2,review.getItems().size());
            assertEquals(first.name(),review.getColumns().getFirst().getCellData(0));assertEquals(second.name(),review.getColumns().getFirst().getCellData(1));
            assertFalse(hint.isVisible());assertFalse(help.isVisible());
            var payments=(javafx.scene.control.Label)controls.get("reviewPaymentsLabel");assertTrue(payments.getText().contains("20.000"));
            for(int[] size:new int[][]{{1180,720},{1024,640},{900,560}}) {
                root.resize(size[0],size[1]);root.applyCss();root.layout();
                var confirm=(javafx.scene.control.Button)controls.get("completeSaleButton");
                assertTrue(confirm.localToScene(confirm.getBoundsInLocal()).getMaxY()<=size[1]+1);assertTrue(confirm.getHeight()>=52);
                if(size[0]==1180) saveSnapshot(root,"sale-quiet-review");
            }
            invoke(loader.getController(),"cancelCheckoutReview");
            ((javafx.scene.control.CheckBox)controls.get("splitPaymentCheckBox")).setSelected(true);
            var firstPayment=(javafx.scene.control.Label)controls.get("primaryPaymentSummary");assertTrue(firstPayment.isVisible());
            ((javafx.scene.control.TextField)controls.get("secondaryAmountField")).setText("5000");cash.setText("11000");
            assertTrue(firstPayment.getText().contains("10.000"));
            root.resize(1180,720);root.applyCss();root.layout();saveSnapshot(root,"sale-quiet-split");
            return null;
        });
    }


    @Test void receiptUsesOptionalHelpAndKeepsPurchaseCostSeparateFromSalePrice() throws Exception {
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();var controls=loader.getNamespace();
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var help=(javafx.scene.control.TitledPane)controls.get("receiptHelpPane");assertFalse(help.isExpanded());
            var status=(javafx.scene.control.Label)controls.get("statusLabel");assertFalse(status.isVisible());
            invoke(loader.getController(),"addRow");
            var state=(javafx.scene.control.Label)controls.get("editorStateLabel");assertFalse(state.isVisible());
            assertFalse(((javafx.scene.control.Label)controls.get("priceHelpLabel")).isVisible());
            var include=(javafx.scene.control.CheckBox)controls.get("includeEditor");include.setSelected(true);assertTrue(state.isVisible());
            assertTrue(((javafx.scene.control.Button)controls.get("saveButton")).isDisabled());
            ((javafx.scene.control.TextField)controls.get("nameEditor")).setText("Producto manual claro "+System.nanoTime());
            @SuppressWarnings("unchecked") var category=(javafx.scene.control.ComboBox<pos.model.Category>)controls.get("categoryEditor");category.getSelectionModel().selectFirst();
            @SuppressWarnings("unchecked") var mode=(javafx.scene.control.ComboBox<pos.model.SaleUnit>)controls.get("modeEditor");mode.setValue(pos.model.SaleUnit.UNIT);
            ((javafx.scene.control.TextField)controls.get("salePriceEditor")).setText("9000");
            assertFalse(state.isVisible());assertFalse(status.isVisible());assertFalse(((javafx.scene.control.Button)controls.get("saveButton")).isDisabled());
            int windows=javafx.stage.Window.getWindows().size();help.setExpanded(true);help.setExpanded(false);
            assertEquals(windows,javafx.stage.Window.getWindows().size());assertTrue(include.isSelected());
            saveSnapshot(root,"receipt-clear-manual");
            var photoLoader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent photoRoot=photoLoader.load();var photo=photoLoader.getNamespace();
            var set=photoLoader.getController().getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
            set.invoke(photoLoader.getController(),List.of(new pos.model.ReceiptCandidate("YOGUR 6 8000 48000","Yogur natural","Revisar",
                    new pos.model.ReceiptAmounts(new java.math.BigDecimal("6"),8000L,48000L,"Importes coherentes"))));
            var table=(javafx.scene.control.TableView<?>)photo.get("draftTable");assertNull(table.getSelectionModel().getSelectedItem());table.getSelectionModel().selectFirst();
            assertEquals("6",((javafx.scene.control.Label)photo.get("purchaseQuantityLabel")).getText());
            assertEquals("8.000",((javafx.scene.control.Label)photo.get("purchaseCostLabel")).getText());
            assertEquals("48.000",((javafx.scene.control.Label)photo.get("purchaseTotalLabel")).getText());
            assertEquals("",((javafx.scene.control.TextField)photo.get("salePriceEditor")).getText(),"A cleaner reference panel must never auto-copy purchase cost into sale price");
            assertTrue(((javafx.scene.control.Label)photo.get("priceHelpLabel")).isVisible());
            assertTrue(((javafx.scene.control.Button)photo.get("saveButton")).isDisabled());
            var photoScene=new javafx.scene.Scene(photoRoot,1180,720);photoScene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            saveSnapshot(photoRoot,"receipt-clear-reference");
            return null;
        });
    }

    @Test void excelHelpIsCollapsedAndRowErrorsStillBlockImport(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        var path=directory.resolve("clarity.xlsx");String category=new pos.repository.CategoryRepository().findAllActive().getFirst().name();
        try(var workbook=new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            var sheet=workbook.createSheet("Productos");var header=sheet.createRow(0);
            String[] columns={"Nombre","Categoria","Modalidad","Precio"};for(int index=0;index<columns.length;index++)header.createCell(index).setCellValue(columns[index]);
            for(int index=1;index<=2;index++) {var row=sheet.createRow(index);row.createCell(0).setCellValue("Excel claro "+index+" "+System.nanoTime());row.createCell(1).setCellValue(index==1?category:"Categoría inexistente "+System.nanoTime());row.createCell(2).setCellValue("Unidad");row.createCell(3).setCellValue(5000);}
            try(var output=java.nio.file.Files.newOutputStream(path)) {workbook.write(output);}
        }
        var loader=onFx(() -> {
            var value=new FXMLLoader(App.class.getResource("product-import.fxml"));Parent root=value.load();
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            assertFalse(((javafx.scene.control.TitledPane)value.getNamespace().get("formatHelpPane")).isExpanded());
            assertFalse(((javafx.scene.control.Label)value.getNamespace().get("summaryLabel")).isVisible());
            var method=value.getController().getClass().getDeclaredMethod("readFile",java.nio.file.Path.class);method.setAccessible(true);method.invoke(value.getController(),path);
            return value;
        });
        awaitFx(() -> !((pos.controller.ProductImportController)loader.getController()).isBusy());
        onFx(() -> {
            var controls=loader.getNamespace();var table=(javafx.scene.control.TableView<?>)controls.get("previewTable");
            assertEquals(2,table.getItems().size());assertTrue(((javafx.scene.control.Button)controls.get("importButton")).isDisabled());
            assertTrue(((javafx.scene.control.Label)controls.get("summaryLabel")).isVisible());
            assertTrue(((javafx.scene.control.Label)controls.get("summaryLabel")).getText().contains("errores"));
            assertFalse(((javafx.scene.control.TitledPane)controls.get("formatHelpPane")).isExpanded());
            saveSnapshot(loader.getRoot(),"excel-clear-errors");return null;
        });
        try(var input=java.nio.file.Files.newInputStream(path);var workbook=new org.apache.poi.xssf.usermodel.XSSFWorkbook(input)) {
            workbook.getSheetAt(0).getRow(2).getCell(1).setCellValue(category);
            try(var output=java.nio.file.Files.newOutputStream(directory.resolve("corrected.xlsx"))) {workbook.write(output);}
        }
        onFx(() -> {var method=loader.getController().getClass().getDeclaredMethod("readFile",java.nio.file.Path.class);method.setAccessible(true);method.invoke(loader.getController(),directory.resolve("corrected.xlsx"));return null;});
        awaitFx(() -> !((pos.controller.ProductImportController)loader.getController()).isBusy());
        onFx(() -> {
            var controls=loader.getNamespace();assertFalse(((javafx.scene.control.Button)controls.get("importButton")).isDisabled());
            assertTrue(((javafx.scene.control.Label)controls.get("summaryLabel")).getText().contains("2 productos"));
            var help=(javafx.scene.control.TitledPane)controls.get("formatHelpPane");help.setExpanded(true);help.setExpanded(false);
            assertFalse(((javafx.scene.control.Button)controls.get("importButton")).isDisabled());
            saveSnapshot(loader.getRoot(),"excel-clear-preview");return null;
        });
    }


    private static void assertInsideWorkViewport(FXMLLoader loader,String fieldName) {
        var pane=(javafx.scene.control.ScrollPane)loader.getNamespace().get("saleWorkPane");
        var viewport=pane.lookup(".viewport");assertNotNull(viewport);
        var field=(javafx.scene.Node)loader.getNamespace().get(fieldName);
        var target=field.localToScene(field.getBoundsInLocal());var visible=viewport.localToScene(viewport.getBoundsInLocal());
        assertTrue(target.getMinY()>=visible.getMinY()-1,fieldName+" is above the visible payment area: "+target+" / "+visible);
        assertTrue(target.getMaxY()<=visible.getMaxY()+1,fieldName+" is below the visible payment area: "+target+" / "+visible);
    }

    @Test void F4AndEscapeRevealSplitCashInACompactWindow() throws Exception {
        var item=product("Cobro compacto visible "+System.nanoTime());
        var holder=new java.util.concurrent.atomic.AtomicReference<javafx.stage.Stage>();
        try {
            onFx(() -> {
                var loader=checkoutLoader(item);var controls=loader.getNamespace();Parent root=loader.getRoot();root.getScene().setRoot(new javafx.scene.Group());
                var scene=new javafx.scene.Scene(root,900,560);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
                var stage=new javafx.stage.Stage();holder.set(stage);stage.setScene(scene);stage.show();
                @SuppressWarnings("unchecked") var primary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)controls.get("primaryPaymentMethod");
                @SuppressWarnings("unchecked") var secondary=(javafx.scene.control.ComboBox<pos.model.PaymentMethod>)controls.get("secondaryPaymentMethod");
                primary.setValue(pos.model.PaymentMethod.CARD);secondary.setValue(pos.model.PaymentMethod.CASH);
                ((javafx.scene.control.CheckBox)controls.get("splitPaymentCheckBox")).setSelected(true);
                ((javafx.scene.control.TextField)controls.get("secondaryAmountField")).setText("1000");
                ((javafx.scene.control.TableView<?>)controls.get("cartTable")).getSelectionModel().selectFirst();
                root.applyCss();root.layout();
                var cash=(javafx.scene.control.TextField)controls.get("secondaryTenderedField");
                checkoutKey((javafx.scene.Node)controls.get("productSearchField"),javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);
                assertSame(cash,scene.getFocusOwner());assertInsideWorkViewport(loader,"secondaryTenderedField");
                cash.setText("1200");((javafx.scene.control.ScrollPane)controls.get("saleWorkPane")).setVvalue(0);
                checkoutKey(cash,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.F4);assertInsideWorkViewport(loader,"secondaryTenderedField");
                pressEnter(cash);var review=(javafx.scene.control.ScrollPane)controls.get("checkoutReviewPane");releaseEnter(review);assertTrue(review.isVisible());
                checkoutKey(review,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
                assertSame(cash,scene.getFocusOwner());assertEquals("1200",cash.getText());assertInsideWorkViewport(loader,"secondaryTenderedField");
                saveSnapshot(root,"split-payment-visible-compact");return null;
            });
        } finally {onFx(() -> {if(holder.get()!=null)holder.get().hide();return null;});}
    }

    @Test void cartEditorAppearsOnlyForSelectionAndEscapeDoesNotApplyChanges() throws Exception {
        var first=product("Editar carrito "+System.nanoTime());var second=product("Otra línea "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(first);var controls=loader.getNamespace();var root=(Parent)loader.getRoot();
            var stage=new javafx.stage.Stage();stage.setScene(root.getScene());stage.show();
            try {
                var cart=(javafx.scene.control.TableView<?>)controls.get("cartTable");
                var editor=(javafx.scene.layout.HBox)controls.get("cartEditRow");
                var edit=(javafx.scene.control.TextField)controls.get("cartEditAmountField");
                var update=(javafx.scene.control.Button)controls.get("updateCartLineButton");var remove=(javafx.scene.control.Button)controls.get("removeCartLineButton");
                assertFalse(editor.isVisible());assertFalse(editor.isManaged());assertTrue(update.isDisabled());assertTrue(remove.isDisabled());
                remove.fire();assertEquals(1,cart.getItems().size());
                cart.getSelectionModel().selectFirst();assertTrue(editor.isVisible());assertFalse(update.isDisabled());
                pressEnter(cart);releaseEnter(edit);assertSame(edit,stage.getScene().getFocusOwner());assertEquals("1",edit.getSelectedText());
                edit.setText("0");pressEnter(edit);releaseEnter(edit);assertEquals("1 und.",cart.getColumns().get(1).getCellData(0));
                assertTrue(((javafx.scene.control.Label)controls.get("feedbackLabel")).isVisible());
                edit.setText("");pressEnter(edit);releaseEnter(edit);
                assertTrue(((javafx.scene.control.Label)controls.get("feedbackLabel")).isVisible());
                checkoutKey(edit,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
                assertFalse(((javafx.scene.control.Label)controls.get("feedbackLabel")).isVisible());
                cart.getSelectionModel().selectFirst();pressEnter(cart);releaseEnter(edit);
                edit.setText("2");pressEnter(edit);releaseEnter(cart);assertEquals("2 und.",cart.getColumns().get(1).getCellData(0));
                cart.getSelectionModel().selectFirst();pressEnter(cart);releaseEnter(edit);edit.setText("3");
                checkoutKey(edit,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);
                assertFalse(editor.isVisible());assertNull(cart.getSelectionModel().getSelectedItem());assertEquals("2 und.",cart.getColumns().get(1).getCellData(0));
                @SuppressWarnings("unchecked") var available=(javafx.scene.control.TableView<pos.model.Product>)controls.get("availableProductsTable");
                available.setItems(javafx.collections.FXCollections.observableArrayList(second));available.getSelectionModel().selectFirst();
                ((javafx.scene.control.TextField)controls.get("entryAmountField")).setText("1");invoke(loader.getController(),"addSelectedProduct");
                assertEquals(2,cart.getItems().size());cart.getSelectionModel().selectFirst();remove.fire();
                assertEquals(1,cart.getItems().size());assertNull(cart.getSelectionModel().getSelectedItem());assertFalse(editor.isVisible());assertTrue(remove.isDisabled());
                saveSnapshot(root,"cart-contextual-actions");return null;
            } finally {stage.hide();}
        });
    }

    @Test void cartOverflowDoesNotPartiallyMutateItsLinesOrTotal() throws Exception {
        var initial=product("Importe límite "+System.nanoTime());var other=product("Importe adicional "+System.nanoTime());
        productService().updateProduct(new pos.model.Product(initial.id(),initial.categoryId(),initial.name(),initial.saleUnit(),java.math.BigDecimal.valueOf(Long.MAX_VALUE),null,true));
        var item=new pos.repository.ProductRepository().findById(initial.id());
        onFx(() -> {
            var loader=checkoutLoader(item);var controls=loader.getNamespace();
            var cart=(javafx.scene.control.TableView<?>)controls.get("cartTable");var total=(javafx.scene.control.Label)controls.get("totalLabel");String before=total.getText();
            cart.getSelectionModel().selectFirst();var edit=(javafx.scene.control.TextField)controls.get("cartEditAmountField");edit.setText("2");invoke(loader.getController(),"updateSelectedLine");
            assertEquals(1,cart.getItems().size());assertEquals("1 und.",cart.getColumns().get(1).getCellData(0));assertEquals(before,total.getText());
            assertTrue(((javafx.scene.control.Label)controls.get("feedbackLabel")).isVisible());
            @SuppressWarnings("unchecked") var available=(javafx.scene.control.TableView<pos.model.Product>)controls.get("availableProductsTable");
            available.setItems(javafx.collections.FXCollections.observableArrayList(other));available.getSelectionModel().selectFirst();
            ((javafx.scene.control.TextField)controls.get("entryAmountField")).setText("1");invoke(loader.getController(),"addSelectedProduct");
            assertEquals(1,cart.getItems().size());assertEquals(before,total.getText());
            assertTrue(((javafx.scene.control.Label)controls.get("entryFeedbackLabel")).isVisible());return null;
        });
    }

    @Test void refreshedPricesCannotOverflowAndReplaceTheDraftBeforeReview() throws Exception {
        var first=product("Precio cambiado al límite "+System.nanoTime());var second=product("Precio acompañante "+System.nanoTime());
        onFx(() -> {
            var loader=checkoutLoader(first);var controls=loader.getNamespace();
            @SuppressWarnings("unchecked") var available=(javafx.scene.control.TableView<pos.model.Product>)controls.get("availableProductsTable");
            available.setItems(javafx.collections.FXCollections.observableArrayList(second));available.getSelectionModel().selectFirst();
            ((javafx.scene.control.TextField)controls.get("entryAmountField")).setText("1");invoke(loader.getController(),"addSelectedProduct");
            var total=(javafx.scene.control.Label)controls.get("totalLabel");String before=total.getText();
            var cash=(javafx.scene.control.TextField)controls.get("primaryTenderedField");cash.setText("10000");long sales=saleCount();
            productService().updateProduct(new pos.model.Product(first.id(),first.categoryId(),first.name(),first.saleUnit(),java.math.BigDecimal.valueOf(Long.MAX_VALUE),null,true));
            pressEnter(cash);releaseEnter(cash);
            assertEquals(sales,saleCount());assertEquals(before,total.getText());
            assertFalse(((javafx.scene.control.ScrollPane)controls.get("checkoutReviewPane")).isVisible());
            assertTrue(((javafx.scene.control.Label)controls.get("checkoutHintLabel")).getText().contains("límite"));return null;
        });
    }


    @Test
    @org.junit.jupiter.api.Tag("shift-simulation")
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named="pos.shiftSimulation",matches="true")
    void simulatedTradingDayReconcilesTwentyCustomersAndReturns() throws Exception {
        ShiftSimulation.run();
    }

    @Test void shortcutsRevealResultsWhenTheCashierResumesSearching() throws Exception {
        String prefix="Equipo ayuda "+System.nanoTime();product(prefix+" A");product(prefix+" B");
        var ui=onFx(() -> keyboardSale(productService()));
        try {
            var search=(javafx.scene.control.TextField)ui.control("productSearchField");
            var table=(javafx.scene.control.TableView<?>)ui.control("availableProductsTable");
            var help=(javafx.scene.Node)ui.control("keyboardHelpLabel");
            var button=(javafx.scene.control.Button)ui.control("saleHelpButton");
            onFx(() -> {button.fire();assertTrue(help.isVisible());search.setText(prefix);assertFalse(help.isVisible());assertTrue(table.isManaged());pressEnter(search);releaseEnter(search);return null;});
            awaitFx(() -> table.getItems().size()==2 && ui.scene().getFocusOwner()==table);
            onFx(() -> {
                button.fire();assertFalse(table.isVisible());search.requestFocus();pressEnter(search);releaseEnter(search);
                assertFalse(help.isVisible());assertTrue(table.isVisible());assertSame(table,ui.scene().getFocusOwner());
                button.fire();search.requestFocus();checkoutKey(search,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.DOWN);
                assertFalse(help.isVisible());assertSame(table,ui.scene().getFocusOwner());assertEquals("Atajos",button.getText());
                saveSnapshot(ui.scene().getRoot(),"team-search-restored");return null;
            });
        } finally {onFx(() -> {ui.stage().hide();return null;});}
    }

    @Test void stockExplainsAnOverlongReasonAndRecoversWithoutWriting() throws Exception {
        var item=product("Equipo stock "+System.nanoTime());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("stock.fxml"));Parent root=loader.load();
            ((pos.controller.StockController)loader.getController()).configure(item);
            var controls=loader.getNamespace();var amount=(javafx.scene.control.TextField)controls.get("amountField");
            var reason=(javafx.scene.control.TextField)controls.get("reasonField");
            var save=(javafx.scene.control.Button)controls.get("saveButton");var error=(javafx.scene.control.Label)controls.get("feedbackLabel");
            amount.setText("3");assertTrue(error.getText().isEmpty());reason.setText("a".repeat(200));assertFalse(save.isDisabled());
            reason.setText("a".repeat(201));assertTrue(save.isDisabled());assertTrue(error.getText().contains("200"));
            assertTrue(reason.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")));
            var stage=new javafx.stage.Stage();stage.setScene(new javafx.scene.Scene(root,900,560));stage.getScene().getStylesheets().add(App.class.getResource("styles.css").toExternalForm());stage.show();
            try {saveSnapshot(root,"team-stock-reason-error");}
            finally {stage.hide();}
            reason.setText("a".repeat(200));assertFalse(save.isDisabled());assertTrue(error.getText().isEmpty());
            assertFalse(reason.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")));
            assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());return null;
        });
    }

    @Test void partialRefundFieldsAreEditableAndRestockDoesNotLeakBetweenProducts() throws Exception {
        var first=product("Equipo unidad "+System.nanoTime());
        var weight=productService().createProduct(new pos.model.Product(0,first.categoryId(),"Equipo gramos "+System.nanoTime(),pos.model.SaleUnit.WEIGHT,null,new java.math.BigDecimal("20000"),true));
        long saleId=new pos.service.SaleService(new pos.repository.SaleRepository()).createSale(
            List.of(new pos.model.SaleDetail(first.id(),2,null),new pos.model.SaleDetail(weight.id(),null,500)),
            List.of(new pos.model.SalePayment(pos.model.PaymentMethod.CASH,20000L,20000L)));
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("history.fxml"));Parent root=loader.load();var controls=loader.getNamespace();new javafx.scene.Scene(root,1180,720);
            @SuppressWarnings("unchecked") var sales=(javafx.scene.control.TableView<pos.model.SaleSummary>)controls.get("salesTable");
            sales.getItems().stream().filter(sale -> sale.id()==saleId).findFirst().ifPresent(sale -> sales.getSelectionModel().select(sale));
            @SuppressWarnings("unchecked") var lines=(javafx.scene.control.TableView<pos.model.SaleLineHistory>)controls.get("saleLinesTable");
            var quantity=(javafx.scene.control.TextField)controls.get("refundQuantityField");var restock=(javafx.scene.control.CheckBox)controls.get("restockCheckBox");
            lines.getSelectionModel().clearSelection();assertTrue(quantity.isDisabled());assertTrue(restock.isDisabled());
            lines.getSelectionModel().selectFirst();assertFalse(quantity.isDisabled());assertTrue(quantity.isEditable());assertFalse(restock.isDisabled());
            quantity.setText("1");restock.setSelected(true);acceptNextConfirmation();lines.getSelectionModel().selectLast();
            assertFalse(quantity.isDisabled());assertFalse(restock.isSelected());assertEquals("500",quantity.getText());
            quantity.setText("100");invoke(loader.getController(),"addRefundLine");
            var pending=(javafx.scene.control.TableView<?>)controls.get("pendingRefundTable");assertEquals(1,pending.getItems().size());
            var stockColumn=(javafx.scene.control.TableColumn<?,?>)controls.get("pendingStockColumn");assertEquals("No reingresa",stockColumn.getCellData(0));
            assertTrue(((javafx.scene.control.Label)controls.get("refundTotalLabel")).getText().contains("2.000"));
            var stage=new javafx.stage.Stage();stage.setScene(root.getScene());stage.getScene().getStylesheets().add(App.class.getResource("styles.css").toExternalForm());stage.show();
            try {
                lines.getSelectionModel().selectFirst();quantity.setText("1");
                root.applyCss();root.layout();
                pos.ui.ScrollFocus.focus((javafx.scene.control.ScrollPane)root.lookup(".history-scroll"),quantity);
                assertSame(quantity,stage.getScene().getFocusOwner());saveSnapshot(root,"team-partial-refund");
            }finally {stage.hide();}
            acceptNextConfirmation();lines.getSelectionModel().clearSelection();assertTrue(quantity.isDisabled());assertTrue(restock.isDisabled());assertEquals(1,pending.getItems().size());return null;
        });
    }

    @Test void productErrorRemainsUntilItsOwnFieldIsCorrected() throws Exception {
        var item=product("Equipo formulario "+System.nanoTime());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("product-form.fxml"));Parent root=loader.load();
            ((pos.controller.ProductFormController)loader.getController()).configure(item);
            var controls=loader.getNamespace();var price=(javafx.scene.control.TextField)controls.get("priceField");var name=(javafx.scene.control.TextField)controls.get("nameField");
            var error=(javafx.scene.control.Label)controls.get("feedbackLabel");price.clear();invoke(loader.getController(),"save");String message=error.getText();assertFalse(message.isBlank());
            name.setText(item.name()+" corregido");assertEquals(message,error.getText());assertTrue(price.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")));
            price.setText("6000");assertTrue(error.getText().isBlank());assertFalse(price.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")));
            assertEquals(item.unitPrice(),new pos.repository.ProductRepository().findById(item.id()).unitPrice());return null;
        });
    }

    @Test void categoryFilterBlocksHiddenActionsAndCancelledSelectionRestoresThem() throws Exception {
        var service=new pos.service.CategoryService(new pos.repository.CategoryRepository());String suffix=Long.toString(System.nanoTime());
        var first=service.createCategory("Equipo cat A "+suffix,"fas-tag","#32A9D2");var second=service.createCategory("Equipo cat B "+suffix,"fas-tag","#32A9D2");
        var holder=new java.util.concurrent.atomic.AtomicReference<FXMLLoader>();var stageHolder=new java.util.concurrent.atomic.AtomicReference<javafx.stage.Stage>();
        try {
            onFx(() -> {
                var loader=new FXMLLoader(App.class.getResource("categories.fxml"));Parent root=loader.load();holder.set(loader);
                var stage=new javafx.stage.Stage();stageHolder.set(stage);stage.setScene(new javafx.scene.Scene(root,1180,720));stage.getScene().getStylesheets().add(App.class.getResource("styles.css").toExternalForm());stage.show();
                @SuppressWarnings("unchecked") var list=(javafx.scene.control.ListView<pos.model.Category>)loader.getNamespace().get("categoryList");
                list.getItems().stream().filter(item -> item.id()==first.id()).findFirst().ifPresent(item -> list.getSelectionModel().select(item));
                var name=(javafx.scene.control.TextField)loader.getNamespace().get("nameField");name.setText("Borrador preservado");
                var search=(javafx.scene.control.TextField)loader.getNamespace().get("searchField");search.setText("sin coincidencias "+suffix);
                assertTrue(list.getItems().isEmpty());assertTrue(((javafx.scene.control.Button)loader.getNamespace().get("deleteButton")).isDisabled());
                assertTrue(((javafx.scene.control.Button)loader.getNamespace().get("toggleStatusButton")).isDisabled());assertEquals("Borrador preservado",name.getText());
                search.clear();cancelNextConfirmation();list.getItems().stream().filter(item -> item.id()==second.id()).findFirst().ifPresent(item -> list.getSelectionModel().select(item));return null;
            });
            onFx(() -> {
                var loader=holder.get();var list=(javafx.scene.control.ListView<?>)loader.getNamespace().get("categoryList");
                assertEquals(first.id(),((pos.model.Category)list.getSelectionModel().getSelectedItem()).id());
                assertEquals("Borrador preservado",((javafx.scene.control.TextField)loader.getNamespace().get("nameField")).getText());
                assertFalse(((javafx.scene.control.Button)loader.getNamespace().get("deleteButton")).isDisabled());assertFalse(((javafx.scene.control.Button)loader.getNamespace().get("toggleStatusButton")).isDisabled());
                saveSnapshot(loader.getRoot(),"team-category-draft-restored");
                ((javafx.scene.control.TextField)loader.getNamespace().get("searchField")).setText(second.name());
                cancelNextConfirmation();
                @SuppressWarnings("unchecked") var typed=(javafx.scene.control.ListView<pos.model.Category>)list;
                typed.getItems().stream().filter(item -> item.id()==second.id()).findFirst().ifPresent(item -> typed.getSelectionModel().select(item));return null;
            });
            onFx(() -> {
                var loader=holder.get();
                assertEquals("Borrador preservado",((javafx.scene.control.TextField)loader.getNamespace().get("nameField")).getText());
                assertTrue(((javafx.scene.control.Button)loader.getNamespace().get("deleteButton")).isDisabled());
                assertTrue(((javafx.scene.control.Button)loader.getNamespace().get("toggleStatusButton")).isDisabled());
                invoke(loader.getController(),"deleteCategory");invoke(loader.getController(),"toggleCategoryStatus");return null;
            });
        } finally {onFx(() -> {if(stageHolder.get()!=null)stageHolder.get().hide();return null;});}
    }

    private static void assertMoneyCellFits(javafx.scene.control.TableView<?> table,String id) {
        boolean found=false;
        for(var node:table.lookupAll(".table-cell")) {
            if(node instanceof javafx.scene.control.TableCell<?,?> cell && !cell.isEmpty() && id.equals(cell.getTableColumn().getId())) {
                var text=new javafx.scene.text.Text(cell.getText());text.setFont(cell.getFont());
                assertTrue(cell.getWidth()-cell.getInsets().getLeft()-cell.getInsets().getRight()+1 >= text.getLayoutBounds().getWidth(),"Money must render without ellipsis: "+cell.getText());found=true;
            }
        }
        assertTrue(found,"Expected a rendered money cell for "+id);
    }

    @Test void groupedCartKeepsNamesQuantitiesPricesAndMoneyReadable() throws Exception {
        var item=product("Yogur natural familiar sin azúcar con frutos del bosque presentación especial "+System.nanoTime());
        productService().updateProduct(new pos.model.Product(item.id(),item.categoryId(),item.name(),item.saleUnit(),new java.math.BigDecimal("5000000"),null,true));
        var priced=new pos.repository.ProductRepository().findById(item.id());
        onFx(() -> {
            var loader=checkoutLoader(priced);var controls=loader.getNamespace();Parent root=loader.getRoot();
            var stage=new javafx.stage.Stage();stage.setScene(root.getScene());stage.show();
            try {
                var cart=(javafx.scene.control.TableView<?>)controls.get("cartTable");
                assertEquals(2,cart.getVisibleLeafColumns().size());
                assertTrue(cart.getColumns().getFirst().getCellData(0).toString().contains(priced.name()+"\n1 und."));
                assertTrue(cart.getColumns().getFirst().getCellData(0).toString().contains("5.000.000"));
                cart.getSelectionModel().selectFirst();((javafx.scene.control.TextField)controls.get("entryAmountField")).requestFocus();
                for(int[] size:new int[][]{{1180,720},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();assertMoneyCellFits(cart,"cartSubtotalColumn");
                    boolean fullName=false;
                    for(var node:cart.lookupAll(".readable-table-text")) if(node instanceof javafx.scene.control.Label label && label.getText().contains(priced.name())) {
                        fullName=true;assertTrue(label.getHeight()+1 >= label.prefHeight(label.getWidth()));
                        javafx.scene.Node row=label;
                        while(row!=null && !(row instanceof javafx.scene.control.TableRow)) row=row.getParent();
                        assertNotNull(row);
                        assertTrue(label.localToScene(label.getBoundsInLocal()).getMaxY()<=row.localToScene(row.getBoundsInLocal()).getMaxY()+1,"The complete name and quantity/price must fit inside its row");
                        var viewport=((javafx.scene.control.ScrollPane)controls.get("saleWorkPane")).lookup(".viewport");
                        assertTrue(label.localToScene(label.getBoundsInLocal()).getMaxY()<=viewport.localToScene(viewport.getBoundsInLocal()).getMaxY()+1,"The complete first cart line must be visible inside the work viewport");
                        var flow=cart.lookup(".virtual-flow");double bottom=flow.localToScene(flow.getBoundsInLocal()).getMaxY();
                        for(var barNode:cart.lookupAll(".scroll-bar")) if(barNode instanceof javafx.scene.control.ScrollBar bar && bar.isVisible() && bar.getOrientation()==javafx.geometry.Orientation.HORIZONTAL) bottom-=bar.getHeight();
                        assertTrue(label.localToScene(label.getBoundsInLocal()).getMaxY()<=bottom+1,"The complete first cart line must fit inside the table viewport");
                        assertEquals(javafx.scene.paint.Color.WHITE,label.getTextFill());
                    }
                    assertTrue(fullName);saveSnapshot(root,"four-cart-"+size[0]);
                }
                return null;
            } finally {stage.hide();}
        });
    }

    @Test void historyGroupsDateAndPreservesFullMonetaryDigitsAtBothSizes() throws Exception {
        var item=product("Historial legible "+System.nanoTime());
        productService().updateProduct(new pos.model.Product(item.id(),item.categoryId(),item.name(),item.saleUnit(),new java.math.BigDecimal("5000000"),null,true));
        new pos.service.SaleService(new pos.repository.SaleRepository()).createSale(List.of(new pos.model.SaleDetail(item.id(),1,null)),List.of(new pos.model.SalePayment(pos.model.PaymentMethod.CASH,5000000L,5000000L)));
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("history.fxml"));Parent root=loader.load();
            var scene=new javafx.scene.Scene(root,1180,720);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var stage=new javafx.stage.Stage();stage.setScene(scene);stage.show();
            try {
                var sales=(javafx.scene.control.TableView<?>)loader.getNamespace().get("salesTable");
                assertEquals(3,sales.getVisibleLeafColumns().size());assertTrue(sales.getColumns().getFirst().getCellData(0).toString().contains("\n"));
                for(int[] size:new int[][]{{1180,720},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();assertMoneyCellFits(sales,"saleTotalColumn");assertMoneyCellFits(sales,"saleNetColumn");
                    assertTrue(sales.localToScene(sales.getBoundsInLocal()).getMaxX()<=size[0]);
                    saveSnapshot(root,"four-history-"+size[0]);
                }
                return null;
            } finally {stage.hide();}
        });
    }

    @Test void catalogUsesDistinctEmptyStatesAndWrapsProductNames() throws Exception {
        var item=product("Producto de nombre largo para comprobar la lectura completa en el catálogo "+System.nanoTime());
        productService().updateProduct(new pos.model.Product(item.id(),item.categoryId(),item.name(),item.saleUnit(),new java.math.BigDecimal("5000000"),null,true));
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("products.fxml"));Parent root=loader.load();var controls=loader.getNamespace();
            var placeholder=(javafx.scene.control.Label)controls.get("productPlaceholder");
            var search=(javafx.scene.control.TextField)controls.get("searchField");var inactive=(javafx.scene.control.CheckBox)controls.get("includeInactiveCheckBox");
            search.setText("sin coincidencias "+System.nanoTime());assertEquals("No hay coincidencias.",placeholder.getText());
            search.clear();assertEquals("No hay productos activos.",placeholder.getText());inactive.setSelected(true);assertEquals("Todavía no hay productos.",placeholder.getText());
            var scene=new javafx.scene.Scene(root,900,560);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var stage=new javafx.stage.Stage();stage.setScene(scene);stage.show();
            try {
                search.setText(item.name());root.applyCss();root.layout();
                assertMoneyCellFits((javafx.scene.control.TableView<?>)controls.get("productTable"),"priceColumn");
                saveSnapshot(root,"four-products-900");
            }
            finally {stage.hide();}
            return null;
        });
    }

    private static void acceptNextConfirmation() {
        javafx.application.Platform.runLater(() -> {
            for(var window:javafx.stage.Window.getWindows().toArray(javafx.stage.Window[]::new)) {
                if(window instanceof javafx.stage.Stage dialog && dialog.getScene()!=null && dialog.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane) {
                    for(var button:pane.getButtonTypes()) if(button.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.OK_DONE) {((javafx.scene.control.Button)pane.lookupButton(button)).fire();return;}
                }
            }
        });
    }
    @Test void reviewedReceiptPersistsOnlyIncludedRowsAtSalePrice() throws Exception {ReceiptAcceptanceReview.run();}
    @Test void backupsProtectDraftsAndPrepareValidatedRecoveryInOneWindow() throws Exception {BackupUiReview.run();}
    @Test void productSearchKeepsLongNamesAvailabilityAndFullPriceReadable() throws Exception {
        var initial=product("Yogur familiar con frutos del bosque en presentacion especial "+System.nanoTime());
        productService().updateProduct(new pos.model.Product(initial.id(),initial.categoryId(),initial.name(),initial.saleUnit(),new java.math.BigDecimal("5000000"),null,true));
        var ui=onFx(() -> keyboardSale(productService()));
        @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)ui.control("availableProductsTable");
        try {
            onFx(() -> {((javafx.scene.control.TextField)ui.control("productSearchField")).setText(initial.name());return null;});
            awaitFx(() -> table.getItems().size()==1 && table.getItems().getFirst().id()==initial.id());
            onFx(() -> {
                assertEquals(2,table.getVisibleLeafColumns().size());
                assertTrue(table.getColumns().getFirst().getCellData(0).toString().contains("Disponible: Sin registrar"));
                table.getSelectionModel().selectFirst();((javafx.scene.control.TextField)ui.control("entryAmountField")).requestFocus();
                Parent root=ui.scene().getRoot();
                for(int[] size:new int[][]{{1180,720},{900,560}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();assertMoneyCellFits(table,"availablePriceColumn");
                    boolean found=false;
                    for(var node:table.lookupAll(".readable-table-text")) if(node instanceof javafx.scene.control.Label label && label.getText().contains(initial.name())) {
                        found=true;assertEquals(javafx.scene.paint.Color.WHITE,label.getTextFill());
                        assertTrue(label.getHeight()+1>=label.prefHeight(label.getWidth()),"The selected product data must not be clipped");
                    }
                    assertTrue(found);saveSnapshot(root,"product-search-readable-"+size[0]);
                }
                return null;
            });
        } finally {onFx(() -> {ui.stage().hide();return null;});}
    }
    @Test void supplierTicketKeepsUnitCostAndPurchaseTotalDistinctInCompactTable() throws Exception {
        String text="Descripcion Cantidad IVA Total\nYOGHURT VITAL LIGHT 140 GR\nPU: 2,000 10 10% 20,000\nYOGHURT FORTIVITAM BOT 180G\nPU: 2,700 10 10% 27,000\nLECHE POLVO ENT BOL 400 GR\nPU: 24,500 1 10% 24,500\nTOTAL A PAGAR 71,500";
        var rows=new pos.service.ReceiptImportService().candidates(text);
        assertEquals(3,rows.size());assertEquals(List.of(2000L,2700L,24500L),rows.stream().map(r->r.amounts().unitCost()).toList());
        assertEquals(List.of(20000L,27000L,24500L),rows.stream().map(r->r.amounts().total()).toList());
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();
            var set=loader.getController().getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);set.invoke(loader.getController(),rows);
            var scene=new javafx.scene.Scene(root,900,560);scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var stage=new javafx.stage.Stage();stage.setScene(scene);stage.show();
            try {
                var table=(javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable");
                var cost=(javafx.scene.control.TableColumn<?,?>)loader.getNamespace().get("costColumn");
                var total=(javafx.scene.control.TableColumn<?,?>)loader.getNamespace().get("totalColumn");
                for(int[] size:new int[][]{{900,560},{1180,720}}) {
                    root.resize(size[0],size[1]);root.applyCss();root.layout();
                    assertTrue(cost.isVisible());assertTrue(total.isVisible(),"Purchase total must not disappear in a compact table");
                    assertEquals("2.000",cost.getCellData(0));assertEquals("20.000",total.getCellData(0));
                    assertMoneyCellFits(table,"costColumn");assertMoneyCellFits(table,"totalColumn");
                    var quantity=(javafx.scene.control.TableColumn<?,?>)loader.getNamespace().get("quantityColumn");
                    assertTrue(quantity.isVisible() || table.getColumns().get(1).getCellData(0).toString().contains("Cantidad: 10"),"Quantity must remain visible alongside unit cost and total");
                    saveSnapshot(root,"supplier-purchase-"+size[0]);
                }
                table.getSelectionModel().selectFirst();
                assertEquals("2.000",((javafx.scene.control.Label)loader.getNamespace().get("purchaseCostLabel")).getText());
                assertEquals("20.000",((javafx.scene.control.Label)loader.getNamespace().get("purchaseTotalLabel")).getText());
                assertEquals("",((javafx.scene.control.TextField)loader.getNamespace().get("salePriceEditor")).getText());
                return null;
            }finally {stage.hide();}
        });
    }
    @Test void inconsistentSupplierAmountsAreVisibleAndNeverPopulateSalePrice() throws Exception {
        onFx(() -> {
            var loader=new FXMLLoader(App.class.getResource("receipt-import.fxml"));Parent root=loader.load();
            new javafx.scene.Scene(root,900,560).getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            var set=loader.getController().getClass().getDeclaredMethod("setCandidates",List.class);set.setAccessible(true);
            set.invoke(loader.getController(),List.of(new pos.model.ReceiptCandidate("YOGUR\nPU: 7,000 10 10% 20,000","Yogur proveedor","Revisar",new pos.service.ReceiptAmountParser().unitPriceLine("PU: 7,000 10 10% 20,000"))));
            var table=(javafx.scene.control.TableView<?>)loader.getNamespace().get("draftTable");table.getSelectionModel().selectFirst();
            assertEquals("Revisar importes",table.getColumns().get(5).getCellData(0));
            var warning=(javafx.scene.control.Label)loader.getNamespace().get("purchaseWarningLabel");assertTrue(warning.isVisible());assertTrue(warning.getText().contains("sin verificar"));
            assertTrue(((javafx.scene.control.TextArea)loader.getNamespace().get("sourceEditor")).getText().contains("No coincide"));
            assertEquals("",((javafx.scene.control.TextField)loader.getNamespace().get("salePriceEditor")).getText());
            table.getSelectionModel().clearSelection();assertTrue(warning.getText().isEmpty());return null;
        });
    }
    private static void requestProductContext(javafx.scene.Node target,boolean keyboard) {
        var bounds=target.localToScreen(target.getBoundsInLocal());
        javafx.event.Event.fireEvent(target,new javafx.scene.input.ContextMenuEvent(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED,8,8,bounds.getMinX()+8,bounds.getMinY()+8,keyboard,new javafx.scene.input.PickResult(target,8,8)));
    }
    @Test void productContextMenuTargetsClickedRowAndPreservesSafeActions() throws Exception {
        String prefix="Menu producto "+System.nanoTime();var first=product(prefix+" A");var second=product(prefix+" B");
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            try {
                App.setRoot("products");Parent shell=stage.getScene().getRoot();
                var search=(javafx.scene.control.TextField)shell.lookup("#searchField");search.setText(prefix);shell.applyCss();shell.layout();
                @SuppressWarnings("unchecked") var table=(javafx.scene.control.TableView<pos.model.Product>)shell.lookup("#productTable");
                var menu=table.getContextMenu();assertNotNull(menu);assertEquals(3,menu.getItems().size());
                assertEquals(List.of("Gestionar stock","Editar producto","Desactivar producto"),menu.getItems().stream().map(javafx.scene.control.MenuItem::getText).toList());
                assertNull(shell.lookup("#stockButton"));assertNull(shell.lookup("#editButton"));assertNull(shell.lookup("#toggleStatusButton"));
                table.getSelectionModel().clearSelection();assertTrue(menu.getItems().stream().allMatch(javafx.scene.control.MenuItem::isDisable));
                requestProductContext(table,true);assertFalse(menu.isShowing());
                table.getSelectionModel().select(table.getItems().stream().filter(p->p.id()==first.id()).findFirst().orElseThrow());
                var clicked=table.lookupAll(".table-row-cell").stream().filter(n->n instanceof javafx.scene.control.TableRow<?> row && !row.isEmpty() && ((pos.model.Product)row.getItem()).id()==second.id()).findFirst().orElseThrow();
                requestProductContext(clicked,false);assertTrue(menu.isShowing());assertEquals(second.id(),table.getSelectionModel().getSelectedItem().id());
                assertTrue(menu.getItems().stream().noneMatch(javafx.scene.control.MenuItem::isDisable));
                saveSnapshot(shell,"products-context-catalogue");saveSnapshot(menu.getScene().getRoot(),"products-context-options");menu.hide();
                var empty=table.lookupAll(".table-row-cell").stream().filter(n->n instanceof javafx.scene.control.TableRow<?> row && row.isEmpty()).findFirst().orElseThrow();
                requestProductContext(empty,false);assertFalse(menu.isShowing());assertEquals(second.id(),table.getSelectionModel().getSelectedItem().id());
                requestProductContext(table.lookup(".column-header"),false);assertFalse(menu.isShowing());
                javafx.event.Event.fireEvent(table,new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",javafx.scene.input.KeyCode.F10,true,false,false,false));
                assertTrue(menu.isShowing(),"Shift+F10 opens actions for the current product");menu.hide();
                menu.getItems().get(1).fire();shell.applyCss();shell.layout();
                assertEquals(second.name(),((javafx.scene.control.TextField)shell.lookup("#nameField")).getText());
                assertSame(shell,stage.getScene().getRoot());((javafx.scene.control.Button)shell.lookup("#backButton")).fire();
                assertEquals(prefix,search.getText());
                menu.getItems().getFirst().fire();shell.applyCss();shell.layout();assertTrue(((javafx.scene.control.Label)shell.lookup("#productLabel")).getText().contains(second.name()));
                assertSame(shell,stage.getScene().getRoot());((javafx.scene.control.Button)shell.lookup("#backButton")).fire();
                cancelNextConfirmation();menu.getItems().get(2).fire();assertTrue(new pos.repository.ProductRepository().findById(second.id()).active());
                acceptNextConfirmation();menu.getItems().get(2).fire();assertFalse(new pos.repository.ProductRepository().findById(second.id()).active());assertTrue(new pos.repository.ProductRepository().findById(first.id()).active());
                ((javafx.scene.control.CheckBox)shell.lookup("#includeInactiveCheckBox")).setSelected(true);
                table.getSelectionModel().select(table.getItems().stream().filter(p->p.id()==second.id()).findFirst().orElseThrow());
                assertEquals("Reactivar producto",menu.getItems().get(2).getText());acceptNextConfirmation();menu.getItems().get(2).fire();assertTrue(new pos.repository.ProductRepository().findById(second.id()).active());
                assertEquals("Desactivar producto",menu.getItems().get(2).getText());
                requestProductContext(table,true);assertTrue(menu.isShowing());search.setText("sin coincidencias "+System.nanoTime());assertFalse(menu.isShowing());assertTrue(menu.getItems().stream().allMatch(javafx.scene.control.MenuItem::isDisable));
                return null;
            }finally {stage.hide();}
        });
    }
    @Test void stockRequiresReleasedEnterBeforeConfirmingAndRecordsOnlyOneMovement() throws Exception {
        var item=product("Stock dos Enter "+System.nanoTime());
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);
            var loader=new FXMLLoader(App.class.getResource("stock.fxml"));Parent root=loader.load();stage.getScene().setRoot(root);
            var controller=(pos.controller.StockController)loader.getController();controller.configure(item);root.applyCss();root.layout();
            var amount=(javafx.scene.control.TextField)loader.getNamespace().get("amountField");
            var reason=(javafx.scene.control.TextField)loader.getNamespace().get("reasonField");
            var save=(javafx.scene.control.Button)loader.getNamespace().get("saveButton");
            amount.setText("10");reason.setText("Compra al proveedor");root.applyCss();root.layout();reason.requestFocus();
            var seen=new java.util.concurrent.atomic.AtomicBoolean();var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
            Platform.runLater(() -> {
                for(var window:List.copyOf(javafx.stage.Window.getWindows())) if(window.isShowing() && window.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane) {
                    seen.set(true);
                    try {
                        assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                        assertEquals(0,new pos.service.StockService(new pos.repository.StockRepository()).history(item.id()).size());
                        assertTrue(pane.getHeaderText().contains("Guardar"));saveSnapshot(pane,"stock-confirm-enter");
                        pressEnter(pane);pressEnter(pane);assertTrue(window.isShowing(),"Held Enter must not confirm the dialog");
                        assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                        releaseEnter(pane);pressEnter(pane);
                    }catch(Throwable error) {failure.set(error);}
                    finally {if(window.isShowing()) pane.getButtonTypes().stream().filter(t->t.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().ifPresent(t->((javafx.scene.control.Button)pane.lookupButton(t)).fire());}
                    return;
                }
            });
            try {
                pressEnter(reason);assertTrue(seen.get(),"The first Enter must open a confirmation");assertNull(failure.get(),()->String.valueOf(failure.get()));
                assertEquals(10L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                releaseEnter(root);pressEnter(reason);releaseEnter(root);save.fire();invoke(controller,"save");
                assertEquals(1,new pos.service.StockService(new pos.repository.StockRepository()).history(item.id()).size());
                assertTrue(save.isDisabled());return null;
            }finally {stage.hide();}
        });
    }
    private static javafx.scene.control.DialogPane activeConfirmation() {
        return javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).filter(w->w.getScene()!=null && w.getScene().getRoot() instanceof javafx.scene.control.DialogPane).map(w->(javafx.scene.control.DialogPane)w.getScene().getRoot()).findFirst().orElseThrow();
    }
    @Test void stockEnterValidatesFieldsAndCancellationPreservesTheDraft() throws Exception {
        var item=product("Stock cancelar Enter "+System.nanoTime());
        onFx(() -> {
            var stage=new javafx.stage.Stage();new App().start(stage);var loader=new FXMLLoader(App.class.getResource("stock.fxml"));Parent root=loader.load();stage.getScene().setRoot(root);
            var controller=(pos.controller.StockController)loader.getController();controller.configure(item);root.applyCss();root.layout();
            var amount=(javafx.scene.control.TextField)loader.getNamespace().get("amountField");var reason=(javafx.scene.control.TextField)loader.getNamespace().get("reasonField");
            var error=(javafx.scene.control.Label)loader.getNamespace().get("feedbackLabel");
            @SuppressWarnings("unchecked") var operation=(javafx.scene.control.ComboBox<pos.model.StockOperation>)loader.getNamespace().get("operationBox");
            try {
                reason.setText("Compra");pressEnter(reason);releaseEnter(root);assertSame(amount,stage.getScene().getFocusOwner());assertFalse(error.getText().isBlank());
                amount.setText("10");reason.clear();pressEnter(amount);releaseEnter(root);assertSame(reason,stage.getScene().getFocusOwner());
                reason.setText("a".repeat(201));pressEnter(reason);releaseEnter(root);assertTrue(error.getText().contains("200"));
                reason.setText("Compra al proveedor");operation.getSelectionModel().clearSelection();pressEnter(reason);releaseEnter(root);assertSame(operation,stage.getScene().getFocusOwner());
                operation.setValue(pos.model.StockOperation.INITIAL);pressEnter(operation);releaseEnter(root);assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
                Platform.runLater(() -> {try {var pane=activeConfirmation();releaseEnter(pane);checkoutKey(pane,javafx.scene.input.KeyEvent.KEY_PRESSED,javafx.scene.input.KeyCode.ESCAPE);}catch(Throwable t){failure.set(t);cancelNextConfirmation();}});
                pressEnter(reason);releaseEnter(root);assertNull(failure.get(),()->String.valueOf(failure.get()));
                assertEquals("10",amount.getText());assertEquals("Compra al proveedor",reason.getText());assertTrue(controller.hasPendingWork());assertFalse(controller.isBusy());
                Platform.runLater(() -> {try {var pane=activeConfirmation();releaseEnter(pane);var cancel=pane.getButtonTypes().stream().filter(t->t.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().orElseThrow();pane.lookupButton(cancel).requestFocus();pressEnter(pane);}catch(Throwable t){failure.set(t);cancelNextConfirmation();}});
                pressEnter(reason);releaseEnter(root);assertNull(failure.get(),()->String.valueOf(failure.get()));
                assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());assertTrue(controller.hasPendingWork());
                return null;
            }finally {stage.hide();}
        });
    }
    @Test void failedStockWriteKeepsDraftAndRequiresAConfirmedRetry() throws Exception {
        var item=product("Stock reintento Enter "+System.nanoTime());
        try(var connection=pos.database.DatabaseManager.getConnection();var statement=connection.createStatement()) {statement.execute("CREATE TRIGGER stock_keyboard_failure BEFORE INSERT ON stock_movement WHEN NEW.product_id="+item.id()+" BEGIN SELECT RAISE(ABORT,'test failure'); END");}
        try {
            onFx(() -> {
                var stage=new javafx.stage.Stage();new App().start(stage);var loader=new FXMLLoader(App.class.getResource("stock.fxml"));Parent root=loader.load();stage.getScene().setRoot(root);
                var controller=(pos.controller.StockController)loader.getController();controller.configure(item);root.applyCss();root.layout();
                var amount=(javafx.scene.control.TextField)loader.getNamespace().get("amountField");var reason=(javafx.scene.control.TextField)loader.getNamespace().get("reasonField");var save=(javafx.scene.control.Button)loader.getNamespace().get("saveButton");
                try {
                    amount.setText("10");reason.setText("Compra recuperada");acceptNextConfirmation();save.fire();
                    assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());assertEquals(0,new pos.service.StockService(new pos.repository.StockRepository()).history(item.id()).size());
                    assertTrue(controller.hasPendingWork());assertFalse(controller.isBusy());assertEquals("10",amount.getText());assertEquals("Compra recuperada",reason.getText());assertFalse(save.isDisabled());
                    assertFalse(((javafx.scene.control.Label)loader.getNamespace().get("feedbackLabel")).getText().isBlank());
                    try(var connection=pos.database.DatabaseManager.getConnection();var statement=connection.createStatement()) {statement.execute("DROP TRIGGER stock_keyboard_failure");}
                    cancelNextConfirmation();pressEnter(reason);releaseEnter(root);assertNull(new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                    acceptNextConfirmation();pressEnter(reason);releaseEnter(root);assertEquals(10L,new pos.repository.ProductRepository().findById(item.id()).stockAmount());
                    assertEquals(1,new pos.service.StockService(new pos.repository.StockRepository()).history(item.id()).size());return null;
                }finally {stage.hide();}
            });
        }finally {try(var connection=pos.database.DatabaseManager.getConnection();var statement=connection.createStatement()) {statement.execute("DROP TRIGGER IF EXISTS stock_keyboard_failure");}}
    }
    private static int assertFixedColumnOrder(java.util.List<? extends javafx.scene.control.TableColumnBase<?,?>> columns) {
        int count=0;
        for(var column:columns) {
            assertFalse(column.isReorderable(),"Movable column: "+column.getId()+" / "+column.getText());count++;
            count+=assertFixedColumnOrder(column.getColumns());
        }
        return count;
    }
    @Test void everyTableKeepsItsDeclaredColumnOrderIncludingHiddenColumns() throws Exception {
        onFx(() -> {
            int tables=0,columns=0;
            try(var files=java.nio.file.Files.list(java.nio.file.Path.of("src","main","resources","pos"))) {
                for(var file:files.filter(p->p.toString().endsWith(".fxml")).toList()) {
                    var loader=new FXMLLoader(App.class.getResource(file.getFileName().toString()));loader.load();
                    for(var control:loader.getNamespace().values()) if(control instanceof javafx.scene.control.TableView<?> table) {
                        tables++;columns+=assertFixedColumnOrder(table.getColumns());
                    }
                }
            }
            assertTrue(tables>=11);assertTrue(columns>=52);
            System.out.println("Fixed column order verified: "+tables+" tables, "+columns+" columns");return null;
        });
    }
    private static void dragColumnHeader(javafx.scene.Node header,javafx.event.EventType<javafx.scene.input.MouseEvent> type,double offset,boolean primaryDown,boolean stillSincePress) {
        var scene=header.localToScene(header.getBoundsInLocal().getWidth()/2+offset,header.getBoundsInLocal().getHeight()/2);
        var screen=header.localToScreen(header.getBoundsInLocal().getWidth()/2+offset,header.getBoundsInLocal().getHeight()/2);
        javafx.event.Event.fireEvent(header,new javafx.scene.input.MouseEvent(type,scene.getX(),scene.getY(),screen.getX(),screen.getY(),javafx.scene.input.MouseButton.PRIMARY,1,false,false,false,false,primaryDown,false,false,false,false,stillSincePress,new javafx.scene.input.PickResult(header,scene.getX(),scene.getY())));
    }
    @Test void draggingPriceHeaderCannotStartReorderingOrMoveItsColumn() throws Exception {
        var ui=onFx(() -> keyboardSale(productService()));
        try {
            onFx(() -> {
                var table=(javafx.scene.control.TableView<?>)ui.control("availableProductsTable");
                ui.scene().getRoot().applyCss();ui.scene().getRoot().layout();
                var price=(javafx.scene.control.TableColumn<?,?>)ui.control("availablePriceColumn");
                var header=table.lookupAll(".column-header").stream().filter(n->n instanceof javafx.scene.control.skin.TableColumnHeader h && h.getTableColumn()==price).findFirst().orElseThrow();
                var headerRow=(javafx.scene.control.skin.TableHeaderRow)table.lookup(".column-header-background");
                var order=List.copyOf(table.getColumns());
                dragColumnHeader(header,javafx.scene.input.MouseEvent.MOUSE_PRESSED,0,true,true);
                try {
                    dragColumnHeader(header,javafx.scene.input.MouseEvent.MOUSE_DRAGGED,-50,true,false);
                    dragColumnHeader(header,javafx.scene.input.MouseEvent.MOUSE_DRAGGED,-170,true,false);
                    assertFalse(headerRow.isReordering(),"A blocked header must not start the blue drag indicator");
                }finally {dragColumnHeader(header,javafx.scene.input.MouseEvent.MOUSE_RELEASED,-170,false,false);}
                assertEquals(order,List.copyOf(table.getColumns()));assertTrue(price.isResizable());assertTrue(price.isSortable());
                saveSnapshot(ui.scene().getRoot(),"sale-fixed-column-order");return null;
            });
        } finally {onFx(() -> {ui.stage().hide();return null;});}
    }
    @Test void systemDialogsShareAVisualStyleWithoutChangingTheirActions() throws Exception {
        onFx(() -> {
            var owner=new javafx.stage.Stage();owner.setScene(new javafx.scene.Scene(new javafx.scene.Group(),900,560));owner.show();
            try {
                for(var type:List.of(javafx.scene.control.Alert.AlertType.CONFIRMATION,javafx.scene.control.Alert.AlertType.WARNING,javafx.scene.control.Alert.AlertType.ERROR,javafx.scene.control.Alert.AlertType.INFORMATION)) {
                    String body="Producto de prueba. Revisa la cantidad y los datos antes de continuar. "+"El trabajo pendiente se conserva al cancelar. ".repeat(4);
                    var accept=new javafx.scene.control.ButtonType(type==javafx.scene.control.Alert.AlertType.CONFIRMATION?"Guardar movimiento":"Entendido",javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
                    var alert=new javafx.scene.control.Alert(type,body,javafx.scene.control.ButtonType.CANCEL,accept);alert.initOwner(owner);
                    alert.setTitle("Aviso de prueba");alert.setHeaderText("Revisa los datos del producto");
                    var pane=alert.getDialogPane();var types=List.copyOf(pane.getButtonTypes());
                    var primary=(javafx.scene.control.Button)pane.lookupButton(accept);boolean defaultBefore=primary.isDefaultButton();
                    var cancel=(javafx.scene.control.Button)pane.lookupButton(javafx.scene.control.ButtonType.CANCEL);boolean cancelBefore=cancel.isCancelButton();
                    pos.ui.AppDialogs.style(alert);var styles=List.copyOf(pane.getStylesheets());pos.ui.AppDialogs.style(alert);
                    assertEquals(types,List.copyOf(pane.getButtonTypes()));assertEquals(styles,List.copyOf(pane.getStylesheets()));
                    assertEquals(1,pane.getStyleClass().stream().filter("app-dialog"::equals).count());
                    assertEquals(body,alert.getContentText());assertEquals("Revisa los datos del producto",alert.getHeaderText());
                    assertEquals(defaultBefore,primary.isDefaultButton());assertEquals(cancelBefore,cancel.isCancelButton());assertEquals(owner,alert.getOwner());
                    try {
                        alert.show();pane.applyCss();pane.layout();assertTrue(primary.isVisible());
                        var text=new javafx.scene.text.Text(primary.getText());text.setFont(primary.getFont());
                        assertTrue(primary.getWidth()-primary.getInsets().getLeft()-primary.getInsets().getRight()+1>=text.getLayoutBounds().getWidth(),"Action label must fit");
                        assertTrue(pane.getWidth()<=900);assertTrue(pane.getHeight()<=560,"Dialog must fit the compact display");
                        saveSnapshot(pane,"dialog-"+type.name().toLowerCase(java.util.Locale.ROOT));
                    }finally {alert.close();}
                }
                var content=new javafx.scene.layout.GridPane();var value=new javafx.scene.control.Label("10 unidades · Saldo previsto: 10 unidades");value.getStyleClass().add("body-text");content.add(value,0,0);
                var custom=new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION,"",javafx.scene.control.ButtonType.CANCEL,javafx.scene.control.ButtonType.OK);custom.initOwner(owner);
                custom.getDialogPane().setContent(content);custom.getDialogPane().setPrefWidth(520);pos.ui.AppDialogs.style(custom);
                assertSame(content,custom.getDialogPane().getContent());assertEquals(520,custom.getDialogPane().getPrefWidth());
                try {custom.show();custom.getDialogPane().applyCss();custom.getDialogPane().layout();assertNotEquals(javafx.scene.paint.Color.WHITE,value.getTextFill());saveSnapshot(custom.getDialogPane(),"dialog-custom-stock");}finally {custom.close();}
                var destructive=new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION,"Se reemplazarán los datos actuales por el respaldo elegido.",javafx.scene.control.ButtonType.CANCEL,javafx.scene.control.ButtonType.OK);destructive.initOwner(owner);
                destructive.getDialogPane().getStyleClass().add("app-dialog-destructive");
                ((javafx.scene.control.Button)destructive.getDialogPane().lookupButton(javafx.scene.control.ButtonType.OK)).setText("Restaurar y cerrar");
                pos.ui.AppDialogs.style(destructive);assertTrue(destructive.getDialogPane().getStyleClass().contains("app-dialog-destructive"));
                try {destructive.show();destructive.getDialogPane().applyCss();destructive.getDialogPane().layout();saveSnapshot(destructive.getDialogPane(),"dialog-destructive");}finally {destructive.close();}
                return null;
            }finally {owner.hide();}
        });
    }
    @Test void discardNoticeExplainsTheDecisionAndKeepsEditingByDefault() throws Exception {
        onFx(() -> {
            var owner=new javafx.stage.Stage();owner.setScene(new javafx.scene.Scene(new javafx.scene.Group(),900,560));owner.show();
            try {
                for(String outcome:List.of("default","escape","discard")) {
                    var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
                    Platform.runLater(() -> {
                        var pane=activeConfirmation(); var window=pane.getScene().getWindow();
                        try {
                            assertEquals("¿Descartar los cambios?",pane.getHeaderText());
                            assertNotNull(pane.getGraphic().lookup(".app-dialog-notice-icon"));
                            var cancelType=pane.getButtonTypes().stream().filter(t->t.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().orElseThrow();
                            var acceptType=pane.getButtonTypes().stream().filter(t->t.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.OK_DONE).findFirst().orElseThrow();
                            var cancel=(javafx.scene.control.Button)pane.lookupButton(cancelType);
                            var accept=(javafx.scene.control.Button)pane.lookupButton(acceptType);
                            assertEquals("Seguir editando",cancel.getText());assertTrue(cancel.isDefaultButton());assertTrue(cancel.isCancelButton());assertFalse(accept.isDefaultButton());
                            pane.applyCss();pane.layout();assertTrue(pane.getHeight()<350);assertTrue(pane.getWidth()<=900);
                            saveSnapshot(pane,"discard-notice-"+outcome);
                            if(outcome.equals("discard"))accept.fire();
                            else if(outcome.equals("escape"))pane.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",javafx.scene.input.KeyCode.ESCAPE,false,false,false,false));
                            else {pressEnter(cancel);releaseEnter(cancel);}
                            assertFalse(window.isShowing(),"The selected action must close the notice: "+outcome);
                        }catch(Throwable error){failure.set(error);}
                        finally {if(window.isShowing())pane.getButtonTypes().stream().filter(t->t.getButtonData()==javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().ifPresent(t->((javafx.scene.control.Button)pane.lookupButton(t)).fire());}
                    });
                    boolean discarded=pos.ui.Confirmations.discard(owner,"El movimiento de stock no se guardó. Si continúas, perderás los cambios.");
                    assertNull(failure.get(),()->String.valueOf(failure.get()));assertEquals(outcome.equals("discard"),discarded);
                }
                return null;
            }finally {owner.hide();}
        });
    }

}
