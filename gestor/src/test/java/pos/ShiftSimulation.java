package pos;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.stage.*;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;
import pos.service.*;

/** Explicitly enabled, isolated, stateful trading-day acceptance scenario. */
final class ShiftSimulation {
    private record Item(String sku,int amount) { }
    private record Customer(String name,List<Item> items,long total,PaymentMethod first,PaymentMethod second,Long secondAmount,Long cash) { }
    private final Map<String,Product> products=new LinkedHashMap<>();
    private final List<SaleHistory> completed=new ArrayList<>();
    private final List<String> events=new ArrayList<>();
    private final List<String> rows=new ArrayList<>();
    private final Path output=Path.of("target","shift-simulation").toAbsolutePath();
    private final ProductService catalogue=new ProductService(new ProductRepository(),new CategoryRepository());
    private final SaleHistoryService history=new SaleHistoryService(new SaleHistoryRepository());
    private Stage stage;
    private Parent saleRoot;
    private Object saleController,historyController;
    private String status="RUNNING";
    private long baselineSales,baselineRefunds;
    private DashboardSummary baselineDashboard;
    private LocalDate day;

    static void run() throws Exception {new ShiftSimulation().execute();}
    private void execute() throws Exception {
        assertTrue(DatabaseManager.databasePath().toAbsolutePath().normalize().startsWith(output.getParent().normalize()),
                "A trading-day simulation must use APPDATA inside this build's target directory");
        Files.createDirectories(output);
        rows.add("cliente,ticket,total,primer_medio,segundo_medio,segundo_importe,efectivo_recibido,vuelto");
        baselineSales=scalar("SELECT COUNT(*) FROM sale");baselineRefunds=scalar("SELECT COUNT(*) FROM refund");
        day=LocalDate.now();baselineDashboard=new DashboardRepository().load(day);
        try {
            seed();
            fx(() -> {stage=new Stage();new App().start(stage);App.setRoot("new-sale");saleRoot=stage.getScene().getRoot();saleController=controller("new-sale");stage.requestFocus();node("productSearchField",TextField.class).requestFocus();return null;});
            for(Customer customer:customers()) serve(customer);
            returns();
            reconcile();
            fx(() -> {
                App.setRoot("new-sale");assertSame(saleRoot,stage.getScene().getRoot());
                node("lastTicketButton",Button.class).fire();assertNotSame(saleRoot,stage.getScene().getRoot());
                stage.getScene().getRoot().applyCss();stage.getScene().getRoot().layout();
                assertEquals(10000,number(((Label)stage.getScene().getRoot().lookup("#ticketTotalLabel")).getText()));
                snapshot(stage.getScene().getRoot(),"last-ticket");
                App.returnFromTicketPreview();assertSame(saleRoot,stage.getScene().getRoot());assertTrue(node("cartTable",TableView.class).getItems().isEmpty());return null;
            });
            assertEquals(baselineSales+20,scalar("SELECT COUNT(*) FROM sale"));
            status="PASSED";event("FINAL","Conciliación correcta; 20 ventas, 3 devoluciones, sin duplicados");
        } catch(Exception|AssertionError failure) {
            status="FAILED";event("FALLO",failure.toString());throw failure;
        } finally {
            if(stage!=null) fx(() -> {
                stage.hide();stage.getScene().setRoot(new Group());
                var views=App.class.getDeclaredField("views");views.setAccessible(true);((Map<?,?>)views.get(null)).clear();
                var scene=App.class.getDeclaredField("scene");scene.setAccessible(true);scene.set(null,null);
                return null;
            });
            Files.write(output.resolve("ventas.csv"),rows,StandardCharsets.UTF_8);
            Files.write(output.resolve("recorrido.txt"),events,StandardCharsets.UTF_8);
            Files.writeString(output.resolve("resultado.txt"),"Estado: "+status+"\nVentas completadas: "+completed.size()+"\nBase aislada: "+DatabaseManager.databasePath()+"\n",StandardCharsets.UTF_8);
        }
    }
    private void seed() {
        var category=new CategoryService(new CategoryRepository()).createCategory("Jornada "+System.nanoTime(),"fas-tag","#3575A0");
        String prefix="SIM "+System.nanoTime()+" ";
        products.put("Y",catalogue.createProduct(new Product(0,category.id(),prefix+"Yogur",SaleUnit.UNIT,BigDecimal.valueOf(5000),null,true,25L)));
        products.put("G",catalogue.createProduct(new Product(0,category.id(),prefix+"Galletas",SaleUnit.UNIT,BigDecimal.valueOf(3000),null,true,20L)));
        products.put("T",catalogue.createProduct(new Product(0,category.id(),prefix+"Torta",SaleUnit.WEIGHT,null,BigDecimal.valueOf(40000),true,8000L)));
        products.put("J",catalogue.createProduct(new Product(0,category.id(),prefix+"Jugo",SaleUnit.UNIT,BigDecimal.valueOf(7000),null,true,3L)));
        event("INICIO","Stock: yogur 25, galletas 20, torta 8000 g, jugo 3");
    }
    private static Item i(String sku,int amount) {return new Item(sku,amount);}
    private static Customer cash(String id,long total,long received,Item... items) {return new Customer(id,List.of(items),total,PaymentMethod.CASH,null,null,received);}
    private static Customer electronic(String id,long total,PaymentMethod method,Item... items) {return new Customer(id,List.of(items),total,method,null,null,null);}
    private static Customer mixed(String id,long total,PaymentMethod first,PaymentMethod second,long secondAmount,long cash,Item... items) {return new Customer(id,List.of(items),total,first,second,secondAmount,cash);}
    private static List<Customer> customers() {
        return List.of(
            cash("A",10000,12000,i("Y",2)),cash("B",9000,9000,i("G",3)),
            electronic("C",10000,PaymentMethod.CARD,i("T",250)),electronic("D",8000,PaymentMethod.TRANSFER,i("Y",1),i("G",1)),
            mixed("E",14000,PaymentMethod.CASH,PaymentMethod.CARD,6000,10000,i("J",2)),
            mixed("F",20000,PaymentMethod.TRANSFER,PaymentMethod.CASH,8000,10000,i("T",500)),
            cash("G",15000,20000,i("Y",3)),electronic("H",13000,PaymentMethod.CARD,i("G",2),i("J",1)),
            cash("I",5000,5000,i("T",125)),cash("J",14000,15000,i("J",2)),cash("K",5000,5000,i("Y",1)),
            electronic("L",12000,PaymentMethod.TRANSFER,i("G",4)),electronic("M",30000,PaymentMethod.CARD,i("T",750)),
            mixed("N",20000,PaymentMethod.CARD,PaymentMethod.CASH,5000,5000,i("Y",2),i("T",250)),
            cash("O",10000,10000,i("J",1),i("G",1)),cash("P",4000,5000,i("T",100)),
            electronic("Q",11000,PaymentMethod.CARD,i("Y",1),i("G",2)),electronic("R",20000,PaymentMethod.TRANSFER,i("Y",4)),
            mixed("S",15000,PaymentMethod.CASH,PaymentMethod.TRANSFER,10000,7000,i("T",375)),cash("T",10000,20000,i("G",1),i("J",1)));
    }
    private void serve(Customer customer) throws Exception {
        if(customer.name().equals("L")) abandonCart();
        if(customer.name().equals("F")) resize(900,560);
        for(Item item:customer.items()) add(item,customer.name().equals("C"),customer.name().equals("A"));
        if(customer.name().equals("A")) fx(() -> {
            var cart=node("cartTable",TableView.class);cart.getSelectionModel().selectFirst();pair(cart,KeyCode.ENTER);
            var edit=node("cartEditAmountField",TextField.class);assertSame(edit,stage.getScene().getFocusOwner());edit.setText("2");pair(edit,KeyCode.ENTER);pair(cart,KeyCode.ESCAPE);
            event("A","Cantidad corregida de 3 a 2 antes de cobrar");return null;
        });
        if(customer.name().equals("H")) {
            add(i("Y",1),false,false);
            fx(() -> {
                var cart=node("cartTable",TableView.class);int index=-1;
                for(int row=0;row<cart.getItems().size();row++) if(((String)((TableColumn<?,?>)cart.getColumns().getFirst()).getCellData(row)).startsWith(products.get("Y").name()+"\n")) index=row;
                assertTrue(index>=0);cart.getSelectionModel().select(index);node("removeCartLineButton",Button.class).fire();assertEquals(2,cart.getItems().size());
                event("H","Producto agregado por error eliminado antes de cobrar");return null;
            });
        }
        fx(() -> {
            assertEquals(customer.total(),number(node("totalLabel",Label.class).getText()));
            if(customer.name().equals("L")) {
                node("primaryPaymentMethod",ComboBox.class).setValue(PaymentMethod.TRANSFER);
                App.setRoot("products");App.setRoot("new-sale");assertSame(saleRoot,stage.getScene().getRoot());
                assertEquals(customer.total(),number(node("totalLabel",Label.class).getText()));assertEquals(PaymentMethod.TRANSFER,node("primaryPaymentMethod",ComboBox.class).getValue());
                event("L","Carrito y pago conservados al consultar Productos");
            }
            node("primaryPaymentMethod",ComboBox.class).setValue(customer.first());
            node("splitPaymentCheckBox",CheckBox.class).setSelected(customer.second()!=null);
            if(customer.second()!=null) {
                node("secondaryPaymentMethod",ComboBox.class).setValue(customer.second());
                node("secondaryAmountField",TextField.class).setText(customer.secondAmount().toString());
            }
            if(customer.cash()!=null) cashField(customer).setText(customer.cash().toString());
            if(customer.name().equals("A")) {
                node("primaryTenderedField",TextField.class).setText("9000");rejectEnter(node("primaryTenderedField",TextField.class));node("primaryTenderedField",TextField.class).setText("12000");event("A","Efectivo insuficiente bloqueado");
            }
            if(customer.name().equals("E")) {
                node("secondaryAmountField",TextField.class).clear();rejectEnter(node("secondaryAmountField",TextField.class));
                node("secondaryAmountField",TextField.class).setText("6000");node("primaryTenderedField",TextField.class).setText("7000");rejectEnter(node("primaryTenderedField",TextField.class));
                node("primaryTenderedField",TextField.class).setText("10000");event("E","División incompleta y efectivo parcial insuficiente bloqueados");
            }
            if(customer.name().equals("G")) {
                node("primaryTenderedField",TextField.class).setText("18000");pair(node("primaryTenderedField",TextField.class),KeyCode.ENTER);assertTrue(node("checkoutReviewPane",ScrollPane.class).isVisible());
                pair(node("checkoutReviewPane",ScrollPane.class),KeyCode.ESCAPE);assertEquals("18000",node("primaryTenderedField",TextField.class).getText());
                node("primaryTenderedField",TextField.class).setText("20000");event("G","Esc conserva datos y permite corregir efectivo");
            }
            pair(node("productSearchField",TextField.class),KeyCode.F4);
            assertFalse(node("completeSaleButton",Button.class).isDisabled());return null;
        });
        // Let layout/focus callbacks run between data entry and confirmation, as in the cashier flow.
        fx(() -> {
            if(customer.name().equals("F")) {assertInsideViewport(cashField(customer));snapshot(saleRoot,"mixed-compact");}
            long before=scalar("SELECT COUNT(*) FROM sale");Node target=stage.getScene().getFocusOwner();assertNotNull(target);
            press(target,KeyCode.ENTER);var review=node("checkoutReviewPane",ScrollPane.class);assertTrue(review.isVisible(),customer.name()+" must enter review");
            assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));
            if(customer.name().equals("A")) {press(review,KeyCode.ENTER);press(review,KeyCode.ENTER);assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));event("A","Enter sostenido no confirma");}
            release(review,KeyCode.ENTER);
            if(customer.name().equals("A") || customer.name().equals("J")) snapshot(saleRoot,customer.name().equals("J")?"stock-warning":"first-review");
            return null;
        });
        if(customer.name().equals("R")) simulateWriteFailure();
        fx(() -> {
            var review=node("checkoutReviewPane",ScrollPane.class);assertTrue(review.isVisible());pair(review,KeyCode.ENTER);
            assertTrue(node("cartTable",TableView.class).getItems().isEmpty());
            assertNotSame(saleRoot,stage.getScene().getRoot(),"Successful checkout opens its ticket");
            var preview=stage.getScene().getRoot();preview.applyCss();preview.layout();
            assertEquals(customer.total(),number(((Label)preview.lookup("#ticketTotalLabel")).getText()));
            var ticketLines=(javafx.scene.layout.VBox)preview.lookup("#ticketLinesContainer");
            for(int index=0;index<customer.items().size();index++) {
                var item=customer.items().get(index);
                var line=(javafx.scene.layout.VBox)ticketLines.getChildren().get(index);
                var amounts=(javafx.scene.layout.HBox)line.getChildren().get(1);
                String description=((Label)amounts.getChildren().getFirst()).getText();
                if(products.get(item.sku()).saleUnit()==SaleUnit.UNIT && item.amount()==1) assertEquals("1 und.",description);
                else assertTrue(description.contains("×"),"Multiple units and weight retain the calculation");
            }
            if(customer.name().equals("A") || customer.name().equals("C") || customer.name().equals("T")) snapshot(preview,"automatic-ticket-"+customer.name());
            long after=scalar("SELECT COUNT(*) FROM sale");
            App.returnFromTicketPreview();assertSame(saleRoot,stage.getScene().getRoot());
            assertEquals(after,scalar("SELECT COUNT(*) FROM sale"));return null;
        });
        await(() -> stage.getScene().getFocusOwner()==node("productSearchField",TextField.class));
        long id=fx(() -> (Long)field(saleController,"lastSaleId"));var saved=history.findSaleHistory(id);
        assertEquals(customer.total(),saved.summary().totalAmount(),customer.name());assertEquals(customer.items().size(),saved.lines().size());
        assertEquals(customer.total(),saved.payments().stream().mapToLong(SalePaymentHistory::appliedAmount).sum());
        long change=saved.payments().stream().filter(p -> p.changeAmount()!=null).mapToLong(SalePaymentHistory::changeAmount).sum();
        long expectedCash=customer.cash()==null?0:customer.first()==PaymentMethod.CASH?customer.total()-(customer.secondAmount()==null?0:customer.secondAmount()):customer.secondAmount();
        assertEquals(customer.cash()==null?0:customer.cash()-expectedCash,change);
        completed.add(saved);rows.add(String.join(",",customer.name(),saved.summary().ticketNumber(),Long.toString(customer.total()),customer.first().name(),customer.second()==null?"":customer.second().name(),customer.secondAmount()==null?"":customer.secondAmount().toString(),customer.cash()==null?"":customer.cash().toString(),Long.toString(change)));
        event(customer.name(),"Venta "+saved.summary().ticketNumber()+" guardada una vez, total "+customer.total()+", vuelto "+change);
        if(customer.name().equals("F")) resize(1180,720);
    }
    private void add(Item item,boolean invalidFirst,boolean correction) throws Exception {
        Product product=products.get(item.sku());
        fx(() -> {var search=node("productSearchField",TextField.class);search.requestFocus();search.setText(product.name());pair(search,KeyCode.ENTER);return null;});
        await(() -> {
            var selected=(Product)node("availableProductsTable",TableView.class).getSelectionModel().getSelectedItem();
            return selected!=null && selected.id()==product.id() && stage.getScene().getFocusOwner()==node("entryAmountField",TextField.class);
        });
        fx(() -> {
            var quantity=node("entryAmountField",TextField.class);int before=node("cartTable",TableView.class).getItems().size();
            if(invalidFirst) {quantity.setText("0");pair(quantity,KeyCode.ENTER);assertEquals(before,node("cartTable",TableView.class).getItems().size());event("C","Peso cero rechazado");}
            quantity.setText(Integer.toString(correction?3:item.amount()));pair(quantity,KeyCode.ENTER);return null;
        });
    }
    private TextField cashField(Customer customer) throws Exception {return node(customer.first()==PaymentMethod.CASH?"primaryTenderedField":"secondaryTenderedField",TextField.class);}
    private void rejectEnter(Node target) throws Exception {long before=scalar("SELECT COUNT(*) FROM sale");pair(target,KeyCode.ENTER);assertFalse(node("checkoutReviewPane",ScrollPane.class).isVisible());assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));}
    private void abandonCart() throws Exception {
        add(i("Y",1),false,false);add(i("J",1),false,false);
        long before=scalar("SELECT COUNT(*) FROM sale"),stock=new ProductRepository().findById(products.get("J").id()).stockAmount();
        fx(() -> {
            respond(false);buttonByText(saleRoot,"Vaciar").fire();assertEquals(2,node("cartTable",TableView.class).getItems().size());
            respond(true);buttonByText(saleRoot,"Vaciar").fire();assertTrue(node("cartTable",TableView.class).getItems().isEmpty());return null;
        });
        assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));assertEquals(stock,new ProductRepository().findById(products.get("J").id()).stockAmount());event("ANULADO","Cliente desiste; cancelar Vaciar conserva y aceptar no registra venta ni descuenta stock");
    }
    private void simulateWriteFailure() throws Exception {
        long before=scalar("SELECT COUNT(*) FROM sale");
        sql("CREATE TRIGGER simulated_write_failure BEFORE INSERT ON sale BEGIN SELECT RAISE(ABORT,'simulated disk failure'); END");
        try {fx(() -> {pair(node("checkoutReviewPane",ScrollPane.class),KeyCode.ENTER);return null;});}
        finally {sql("DROP TRIGGER simulated_write_failure");}
        fx(() -> {
            assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));assertEquals(1,node("cartTable",TableView.class).getItems().size());assertFalse(node("checkoutReviewPane",ScrollPane.class).isVisible());
            assertSame(node("completeSaleButton",Button.class),stage.getScene().getFocusOwner(),"After a cashless save failure, retry must be reachable by keyboard without finding a new focus");
            pair(stage.getScene().getFocusOwner(),KeyCode.ENTER);assertTrue(node("checkoutReviewPane",ScrollPane.class).isVisible());assertEquals(before,scalar("SELECT COUNT(*) FROM sale"));return null;
        });
        event("R","Fallo de escritura sin pérdida del carrito; nueva revisión para reintentar");
    }
    private void returns() throws Exception {
        fx(() -> {App.setRoot("history");historyController=controller("history");return null;});
        refund(completed.get(0),"Y",1,true,PaymentMethod.CASH,5000);
        refund(completed.get(1),"G",1,false,PaymentMethod.CASH,3000);
        refund(completed.get(2),"T",100,true,PaymentMethod.TRANSFER,4000);
        fx(() -> {
            selectHistory(completed.get(0).summary().id());selectHistoryLine(products.get("Y").name());
            hnode("refundQuantityField",TextField.class).setText("2");pair(hnode("refundQuantityField",TextField.class),KeyCode.ENTER);
            assertTrue(hnode("pendingRefundTable",TableView.class).getItems().isEmpty());assertTrue(hnode("saveRefundButton",Button.class).isDisabled());
            assertEquals(baselineRefunds+3,scalar("SELECT COUNT(*) FROM refund"));
            hnode("refundQuantityField",TextField.class).setText("1");pair(hnode("refundQuantityField",TextField.class),KeyCode.ENTER);
            hnode("refundReasonField",TextField.class).setText("Devolución cancelada de prueba");respond(false);hnode("saveRefundButton",Button.class).fire();
            assertEquals(1,hnode("pendingRefundTable",TableView.class).getItems().size());assertEquals(baselineRefunds+3,scalar("SELECT COUNT(*) FROM refund"));
            respond(false);selectHistory(completed.get(1).summary().id());return null;
        });
        await(() -> ((SaleSummary)hnode("salesTable",TableView.class).getSelectionModel().getSelectedItem()).id()==completed.get(0).summary().id());
        fx(() -> {
            assertEquals(1,hnode("pendingRefundTable",TableView.class).getItems().size());respond(true);selectHistory(completed.get(1).summary().id());
            assertTrue(hnode("pendingRefundTable",TableView.class).getItems().isEmpty());snapshot(stage.getScene().getRoot(),"history-refunds");return null;
        });
        event("DEVOLUCIONES","3 guardadas; exceso de devolución bloqueado; cancelación y protección del borrador comprobadas");
    }
    private void refund(SaleHistory sale,String sku,int amount,boolean restock,PaymentMethod method,long expected) throws Exception {
        fx(() -> {
            selectHistory(sale.summary().id());selectHistoryLine(products.get(sku).name());hnode("restockCheckBox",CheckBox.class).setSelected(restock);
            hnode("refundQuantityField",TextField.class).setText(Integer.toString(amount));pair(hnode("refundQuantityField",TextField.class),KeyCode.ENTER);
            assertEquals(1,hnode("pendingRefundTable",TableView.class).getItems().size());hnode("refundReasonField",TextField.class).setText(restock?"Mercadería apta de prueba":"Producto dañado de prueba");
            hnode("refundPaymentComboBox",ComboBox.class).setValue(method);if(method==PaymentMethod.TRANSFER)hnode("transferReferenceField",TextField.class).setText("SIM-REF-03");
            respond(true);hnode("saveRefundButton",Button.class).fire();assertTrue(hnode("pendingRefundTable",TableView.class).getItems().isEmpty());return null;
        });
        var result=history.findSaleHistory(sale.summary().id());assertEquals(expected,result.summary().refundedAmount());assertEquals(restock,result.refunds().getFirst().details().getFirst().restock());
    }
    @SuppressWarnings("unchecked") private void selectHistory(long saleId) throws Exception {
        var table=(TableView<SaleSummary>)hnode("salesTable",TableView.class);var sale=table.getItems().stream().filter(s -> s.id()==saleId).findFirst().orElseThrow();table.getSelectionModel().select(sale);
    }
    @SuppressWarnings("unchecked") private void selectHistoryLine(String name) throws Exception {
        var table=(TableView<SaleLineHistory>)hnode("saleLinesTable",TableView.class);table.getSelectionModel().select(table.getItems().stream().filter(s -> s.productName().equals(name)).findFirst().orElseThrow());
    }
    private void reconcile() throws Exception {
        assertEquals(20,completed.size());assertEquals(20,completed.stream().map(s -> s.summary().ticketNumber()).distinct().count());
        String saleIds=completed.stream().map(s -> Long.toString(s.summary().id())).collect(java.util.stream.Collectors.joining(","));
        String where=" WHERE sale_id IN ("+saleIds+")";
        assertEquals(255000,scalar("SELECT SUM(total_amount) FROM sale WHERE id IN ("+saleIds+")"));
        assertEquals(26,scalar("SELECT COUNT(*) FROM sale_detail"+where));assertEquals(24,scalar("SELECT COUNT(*) FROM sale_payment"+where));
        assertEquals(108000,scalar("SELECT SUM(applied_amount) FROM sale_payment"+where+" AND method='CASH'"));
        assertEquals(133000,scalar("SELECT SUM(tendered_amount) FROM sale_payment"+where+" AND method='CASH'"));
        assertEquals(25000,scalar("SELECT SUM(change_amount) FROM sale_payment"+where+" AND method='CASH'"));
        assertEquals(85000,scalar("SELECT SUM(applied_amount) FROM sale_payment"+where+" AND method='CARD'"));
        assertEquals(62000,scalar("SELECT SUM(applied_amount) FROM sale_payment"+where+" AND method='TRANSFER'"));
        assertEquals(3,scalar("SELECT COUNT(*) FROM refund"+where));assertEquals(12000,scalar("SELECT SUM(total_amount) FROM refund"+where));
        long refunded=0;for(var sale:completed)refunded+=history.findSaleHistory(sale.summary().id()).summary().refundedAmount();assertEquals(12000,refunded);assertEquals(243000,255000-refunded);
        assertEquals(8000,scalar("SELECT SUM(applied_amount) FROM refund_payment WHERE method='CASH' AND refund_id IN (SELECT id FROM refund"+where+")"));
        assertEquals(4000,scalar("SELECT SUM(applied_amount) FROM refund_payment WHERE method='TRANSFER' AND refund_id IN (SELECT id FROM refund"+where+")"));
        Map<String,Long> expected=Map.of("Y",12L,"G",6L,"T",5750L,"J",-4L);
        for(var entry:expected.entrySet())assertEquals(entry.getValue(),new ProductRepository().findById(products.get(entry.getKey()).id()).stockAmount(),"Stock "+entry.getKey());
        String productIds=products.values().stream().map(p -> Long.toString(p.id())).collect(java.util.stream.Collectors.joining(","));
        assertEquals(32,scalar("SELECT COUNT(*) FROM stock_movement WHERE product_id IN ("+productIds+")"));
        if(LocalDate.now().equals(day)) {
            var dashboard=new DashboardRepository().load(day);assertEquals(baselineDashboard.salesToday()+20,dashboard.salesToday());assertEquals(baselineDashboard.revenueToday()+255000,dashboard.revenueToday());assertEquals(baselineDashboard.refundsToday()+3,dashboard.refundsToday());
        }
        Files.writeString(output.resolve("conciliacion.csv"),"concepto,esperado,verificado\nventas,20,20\nimporte_ventas,255000,255000\nefectivo_aplicado,108000,108000\nefectivo_recibido,133000,133000\nvuelto,25000,25000\ntarjeta,85000,85000\ntransferencia,62000,62000\nreembolsos,12000,12000\nneto,243000,243000\nstock_yogur,12,12\nstock_galletas,6,6\nstock_torta_gramos,5750,5750\nstock_jugo,-4,-4\n",StandardCharsets.UTF_8);
    }
    private void assertInsideViewport(Node control) throws Exception {
        var pane=node("saleWorkPane",ScrollPane.class);var viewport=pane.lookup(".viewport");
        var target=control.localToScene(control.getBoundsInLocal());var visible=viewport.localToScene(viewport.getBoundsInLocal());
        assertTrue(target.getMinY()>=visible.getMinY()-1 && target.getMaxY()<=visible.getMaxY()+1,"Focused payment must remain visible");
    }
    private void resize(double width,double height) throws Exception {
        fx(() -> {double borderX=stage.getWidth()-stage.getScene().getWidth(),borderY=stage.getHeight()-stage.getScene().getHeight();stage.setWidth(width+borderX);stage.setHeight(height+borderY);return null;});
        await(() -> Math.abs(stage.getScene().getWidth()-width)<2 && Math.abs(stage.getScene().getHeight()-height)<2);
    }
    private static Button buttonByText(Parent root,String text) {return root.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b -> text.equals(b.getText())).findFirst().orElseThrow();}
    private static void respond(boolean accept) {
        Platform.runLater(() -> {
            for(Window window:List.copyOf(Window.getWindows()))if(window.getScene()!=null && window.getScene().getRoot() instanceof DialogPane pane) {
                var type=pane.getButtonTypes().stream().filter(b -> accept?b.getButtonData()==ButtonBar.ButtonData.OK_DONE:b.getButtonData()==ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().orElseThrow();
                ((Button)pane.lookupButton(type)).fire();return;
            }
            fail("Expected an application confirmation dialog");
        });
    }
    private <T> T node(String name,Class<T> type) throws Exception {return type.cast(field(saleController,name));}
    private <T> T hnode(String name,Class<T> type) throws Exception {return type.cast(field(historyController,name));}
    private static Object field(Object target,String name) throws Exception {var field=target.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(target);}
    private static Object controller(String name) throws Exception {var field=App.class.getDeclaredField("views");field.setAccessible(true);var view=((Map<?,?>)field.get(null)).get(name);var accessor=view.getClass().getDeclaredMethod("controller");accessor.setAccessible(true);return accessor.invoke(view);}
    private static long number(String text) {return Long.parseLong(text.replaceAll("[^0-9]",""));}
    private static void press(Node node,KeyCode key) {node.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",key,false,false,false,false));}
    private static void release(Node node,KeyCode key) {node.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED,"","",key,false,false,false,false));}
    private static void pair(Node node,KeyCode key) {press(node,key);release(node,key);}
    private static <T> T fx(Callable<T> action) throws Exception {var task=new FutureTask<T>(action);Platform.runLater(task);return task.get(30,TimeUnit.SECONDS);}
    private static void await(Callable<Boolean> condition) throws Exception {long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);while(System.nanoTime()<end){if(fx(condition))return;Thread.sleep(20);}assertTrue(fx(condition),"Timed out waiting for cashier UI state");}
    private static long scalar(String sql) throws Exception {try(var c=DatabaseManager.getConnection();var q=c.createStatement();var result=q.executeQuery(sql)){assertTrue(result.next());return result.getLong(1);}}
    private static void sql(String sql) throws Exception {try(var c=DatabaseManager.getConnection();var q=c.createStatement()){q.execute(sql);}}
    private void event(String phase,String detail) {events.add(phase+" | "+detail);}
    private void snapshot(Parent root,String name) throws Exception {
        root.applyCss();root.layout();var image=root.snapshot(null,null);int width=(int)image.getWidth(),height=(int)image.getHeight();
        var png=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);var reader=image.getPixelReader();
        for(int y=0;y<height;y++)for(int x=0;x<width;x++)png.setRGB(x,y,reader.getArgb(x,y));
        javax.imageio.ImageIO.write(png,"png",output.resolve(name+".png").toFile());
    }
}
