package pos;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import pos.controller.ReceiptImportController;
import pos.database.DatabaseManager;
import pos.model.Category;
import pos.model.ReceiptAmounts;
import pos.model.ReceiptCandidate;
import pos.model.SaleUnit;
import pos.repository.CategoryRepository;
import pos.repository.ProductRepository;
import pos.service.CategoryService;

/** End-to-end acceptance of reviewed receipt rows, after the shared JavaFX startup. */
final class ReceiptAcceptanceReview {
    private ReceiptAcceptanceReview() { }

    static void run() throws Exception {
        assertFalse(Platform.isFxApplicationThread(), "Invoke this acceptance from the JUnit thread");
        assertTrue(DatabaseManager.databasePath().toAbsolutePath().normalize()
                .startsWith(Path.of("target").toAbsolutePath().normalize()),
                "Receipt acceptance must use APPDATA inside this build's target directory");

        String suffix = Long.toString(System.nanoTime());
        String reviewedName = "Aceptacion OCR revisado " + suffix;
        String excludedName = "Aceptacion OCR excluido " + suffix;
        var category = new CategoryService(new CategoryRepository())
                .createCategory("Aceptacion OCR " + suffix, "fas-tag", "#446688");
        long before = productCount();
        var stageHolder = new AtomicReference<Stage>();
        var controllerHolder = new AtomicReference<ReceiptImportController>();
        try {
            fx(() -> {
                var stage = new Stage();
                stageHolder.set(stage);
                new App().start(stage);
                App.setRoot("products");
                App.<ReceiptImportController>showProductTask("receipt-import", "Revisar ticket", controller -> {
                    controllerHolder.set(controller);
                    try {
                        var setCandidates = ReceiptImportController.class.getDeclaredMethod("setCandidates", List.class);
                        setCandidates.setAccessible(true);
                        setCandidates.invoke(controller, List.of(
                                new ReceiptCandidate("YOGUR 1 x 2000 = 2000", "OCR por revisar " + suffix,
                                        "Revisar", new ReceiptAmounts(BigDecimal.ONE, 2000L, 2000L,
                                                "Referencia de compra de prueba")),
                                new ReceiptCandidate("LINEA EXCLUIDA", excludedName, "Revisar")));
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalStateException(exception);
                    }
                });
                var controller = controllerHolder.get();
                var table = control(controller, "draftTable", TableView.class);
                assertEquals(2, table.getItems().size());
                table.getSelectionModel().select(0);
                assertEquals("2.000", control(controller, "purchaseCostLabel", Label.class).getText());
                var price = control(controller, "salePriceEditor", TextField.class);
                assertEquals("", price.getText(), "Purchase cost must not become sale price");
                control(controller, "nameEditor", TextField.class).setText(reviewedName);
                @SuppressWarnings("unchecked")
                var categories = (ComboBox<Category>) control(controller, "categoryEditor", ComboBox.class);
                categories.getItems().stream().filter(item -> item.id() == category.id()).findFirst()
                        .ifPresentOrElse(categories::setValue, () -> fail("The active category must be selectable"));
                @SuppressWarnings("unchecked")
                var modes = (ComboBox<SaleUnit>) control(controller, "modeEditor", ComboBox.class);
                modes.setValue(SaleUnit.UNIT);
                price.setText("3500");
                var include = control(controller, "includeEditor", CheckBox.class);
                assertFalse(include.isSelected());
                include.fire();
                assertTrue(include.isSelected());
                assertTrue(control(table.getItems().get(0), "selected", BooleanProperty.class).get());
                assertFalse(control(table.getItems().get(1), "selected", BooleanProperty.class).get());
                assertFalse(control(table.getItems().get(1), "validation", javafx.beans.property.StringProperty.class)
                        .get().isBlank(), "The excluded row must really be invalid");
                assertTrue(control(controller, "statusCountsLabel", Label.class).getText().startsWith("1 seleccionado"));
                var save = control(controller, "saveButton", Button.class);
                assertFalse(save.isDisabled(), "An invalid excluded row must not block a reviewed included row");
                assertEquals(before, productCount(), "Review and inclusion alone must not persist products");
                save.fire();
                return null;
            });

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            boolean finished = false;
            while (System.nanoTime() < deadline) {
                finished = fx(() -> !controllerHolder.get().isBusy());
                if (finished) break;
                Thread.sleep(20);
            }
            assertTrue(finished, "The asynchronous receipt save must finish");
            fx(() -> {
                var controller = controllerHolder.get();
                assertEquals(1, controller.getImportedCount(), "Only the included row must be saved");
                assertNull(stageHolder.get().getScene().getRoot().lookup("#draftTable"),
                        "Successful save must return to the catalogue");
                return null;
            });
            assertEquals(before + 1, productCount());
            var repository = new ProductRepository();
            var saved = repository.findByName(reviewedName, false);
            assertEquals(1, saved.size());
            var product = saved.getFirst();
            assertEquals(reviewedName, product.name());
            assertEquals(category.id(), product.categoryId());
            assertEquals(SaleUnit.UNIT, product.saleUnit());
            assertEquals(0, BigDecimal.valueOf(3500).compareTo(product.unitPrice()),
                    "The reviewed sale price must be stored instead of the 2000 purchase cost");
            assertNull(product.pricePerKg());
            assertNull(product.stockAmount(), "A supplier receipt is not a physical stock count");
            assertTrue(product.active());
            assertTrue(repository.findByName(excludedName, false).isEmpty());
        } finally {
            fx(() -> {
                if (stageHolder.get() != null) {
                    stageHolder.get().hide();
                    stageHolder.get().getScene().setRoot(new Group());
                    var views = App.class.getDeclaredField("views"); views.setAccessible(true);
                    ((java.util.Map<?, ?>) views.get(null)).clear();
                    for (String name : List.of("scene", "currentScreen", "productTask", "catalogContent", "productWorkspace")) {
                        var field = App.class.getDeclaredField(name); field.setAccessible(true); field.set(null, null);
                    }
                }
                return null;
            });
        }
    }

    private static long productCount() throws Exception {
        try (var connection = DatabaseManager.getConnection();
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT COUNT(*) FROM product")) {
            assertTrue(rows.next());
            return rows.getLong(1);
        }
    }

    private static <T> T control(Object target, String name, Class<T> type) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        if (Platform.isFxApplicationThread()) return action.call();
        var task = new FutureTask<T>(action);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }
}