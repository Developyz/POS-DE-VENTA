package pos;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import pos.controller.SaleHistoryController;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;
import pos.service.*;

/** Explicit executable acceptance check; run with APPDATA isolated below this build's target. */
public final class RefundDraftReview {
    private static Stage stage;
    private static Parent root;
    private static SaleHistoryController controller;
    private static long firstSale,secondSale,baselineRefunds;
    private static final Path OUTPUT=Path.of("target","refund-draft-review");
    public static void main(String[] args) throws Exception {
        var isolated=Path.of(System.getenv("APPDATA")).toAbsolutePath().normalize();
        check(isolated.startsWith(Path.of("target").toAbsolutePath().normalize()),"Use APPDATA inside this build's target");
        DatabaseManager.initialize();
        seed();
        var started=new CountDownLatch(1);Platform.startup(started::countDown);check(started.await(20,TimeUnit.SECONDS),"JavaFX startup");Platform.setImplicitExit(false);
        try {
            fx(() -> {stage=new Stage();new App().start(stage);stage.setTitle("Prueba aislada de devoluciones");App.setRoot("history");root=stage.getScene().getRoot();controller=(SaleHistoryController)cachedController("history");chooseSale(firstSale);return null;});
            selectionAndDraft();navigationAndSales();addingAndSaving();searchAndPresentation();
            check(refundCount()==baselineRefunds,"Draft operations must not write refunds");
            Files.createDirectories(OUTPUT);Files.writeString(OUTPUT.resolve("resultado.txt"),"PASSED: selección, cantidad, reingreso, navegación, cancelaciones, confirmación y lectura; sin reembolsos nuevos.\n");
            System.out.println("Refund draft acceptance: PASSED");
        } finally {fx(() -> {if(stage!=null)stage.hide();return null;});Platform.exit();}
    }
    private static void seed() throws Exception {
        String suffix=Long.toString(System.nanoTime());
        var category=new CategoryService(new CategoryRepository()).createCategory("Devolución "+suffix,"fas-tag","#32A9D2");
        var service=new ProductService(new ProductRepository(),new CategoryRepository());
        var unit=service.createProduct(new Product(0,category.id(),"Yogur natural familiar con frutos del bosque presentación especial "+suffix,SaleUnit.UNIT,new java.math.BigDecimal("5000"),null,true));
        var weight=service.createProduct(new Product(0,category.id(),"Torta artesanal de chocolate por peso "+suffix,SaleUnit.WEIGHT,null,new java.math.BigDecimal("20000"),true));
        var saleService=new SaleService(new SaleRepository());
        firstSale=saleService.createSale(List.of(new SaleDetail(unit.id(),2,null),new SaleDetail(weight.id(),null,500)),List.of(new SalePayment(PaymentMethod.CASH,20000L,20000L)));
        secondSale=saleService.createSale(List.of(new SaleDetail(unit.id(),1,null)),List.of(new SalePayment(PaymentMethod.CASH,5000L,5000L)));
        baselineRefunds=refundCount();
    }
    private static void selectionAndDraft() throws Exception {
        fx(() -> {
            lines().getSelectionModel().selectFirst();check(!quantity().isDisabled(),"Quantity editable");check("2".equals(quantity().getText()),"Maximum is prefilled");check(!controller.hasPendingWork(),"Selecting is not editing");
            quantity().setText("02");check(!controller.hasPendingWork(),"Equivalent numeric quantity is clean");quantity().setText("1");restock().setSelected(true);check(controller.hasPendingWork(),"Unadded changes are pending");
            respond(false);lines().getSelectionModel().selectLast();return null;
        });
        fx(() -> {check(lines().getSelectionModel().getSelectedIndex()==0,"Cancelled line switch restores selection");check("1".equals(quantity().getText())&&restock().isSelected(),"Cancelled line switch preserves editor");respond(true);lines().getSelectionModel().selectLast();return null;});
        fx(() -> {check("500".equals(quantity().getText())&&!restock().isSelected(),"Accepted line switch resets to the new product");check(!controller.hasPendingWork(),"New maximum is not a draft");return null;});
    }
    private static void navigationAndSales() throws Exception {
        fx(() -> {quantity().setText("100");App.setRoot("products");App.setRoot("history");check(stage.getScene().getRoot()==root,"Cached history view");check("100".equals(quantity().getText()),"Navigation preserves unadded quantity");respond(false);chooseSale(secondSale);return null;});
        fx(() -> {check(sales().getSelectionModel().getSelectedItem().id()==firstSale,"Cancelled sale switch restores ticket");check("100".equals(quantity().getText()),"Cancelled sale switch preserves amount");respond(true);chooseSale(secondSale);return null;});
        fx(() -> {check(sales().getSelectionModel().getSelectedItem().id()==secondSale,"Accepted sale switch");check(!controller.hasPendingWork(),"Discard clears draft");check(quantity().isDisabled(),"No product selected on a new ticket");return null;});
    }
    private static void addingAndSaving() throws Exception {
        fx(() -> {chooseSale(firstSale);lines().getSelectionModel().selectFirst();quantity().setText("1");restock().setSelected(true);invoke("addRefundLine");check(pending().getItems().size()==1,"Add consumes draft");check(quantity().getText().isEmpty()&&!restock().isSelected(),"Editor cleared after add");lines().getSelectionModel().selectLast();check("500".equals(quantity().getText()),"Switch after add needs no discard");quantity().setText("100");restock().setSelected(true);field("refundReasonField",TextField.class).setText("Prueba aislada");respond(false);invoke("saveRefund");return null;});
        fx(() -> {check("100".equals(quantity().getText())&&restock().isSelected(),"Cancel save draft discard preserves editor");check(pending().getItems().size()==1,"Cancel keeps added products");respond(true,false);invoke("saveRefund");return null;});
        fx(() -> {check("500".equals(quantity().getText())&&!restock().isSelected(),"Unadded changes discarded before payment confirmation");check(pending().getItems().size()==1,"Financial cancellation keeps pending refund");quantity().setText("100");invoke("addRefundLine");check(pending().getItems().size()==2,"Second line added");var stock=field("pendingStockColumn",TableColumn.class);check("Reingresa".equals(stock.getCellData(0)),"First captured restock flag is immutable");check("No reingresa".equals(stock.getCellData(1)),"Second flag independent");return null;});
        check(refundCount()==baselineRefunds,"No financial persistence on either cancellation");
    }
    private static void searchAndPresentation() throws Exception {
        fx(() -> {respond(false);invoke("searchSales");check(pending().getItems().size()==2,"Cancelled search preserves pending rows");respond(true);invoke("clearSearch");check(pending().getItems().isEmpty(),"Accepted search clears draft");chooseSale(firstSale);lines().getSelectionModel().selectFirst();check(!controller.hasPendingWork(),"Prefilled selection still clean");check(lines().getVisibleLeafColumns().size()==2,"Summary and subtotal remain visible");String text=field("lineProductColumn",TableColumn.class).getCellData(0).toString();check(text.contains("Vendido: 2")&&text.contains("Devuelto: 0")&&text.contains("5.000"),"Summary preserves quantities and price");return null;});
        for(int[] size:new int[][]{{1180,720},{900,560}}) {
            fx(() -> {double borderWidth=stage.getWidth()-stage.getScene().getWidth(),borderHeight=stage.getHeight()-stage.getScene().getHeight();stage.setWidth(size[0]+borderWidth);stage.setHeight(size[1]+borderHeight);return null;});
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
            while(!fx(() -> Math.abs(stage.getScene().getWidth()-size[0])<1 && Math.abs(stage.getScene().getHeight()-size[1])<1)) {
                check(System.nanoTime()<deadline,"Actual scene dimensions must match requested review size");Thread.sleep(30);
            }
            fx(() -> {root.resize(stage.getScene().getWidth(),stage.getScene().getHeight());root.applyCss();root.layout();var pane=(ScrollPane)root.lookup(".history-scroll");pane.setVvalue(0);pane.layout();snapshot("history-refund-draft-"+size[0]);
                pos.ui.ScrollFocus.focus(pane,lines());root.applyCss();root.layout();
                boolean found=false;
                for(var node:lines().lookupAll(".readable-table-text")) if(node instanceof Label label && label.getText().startsWith("Yogur")) {
                    found=true;var bounds=label.localToScene(label.getBoundsInLocal());var flow=lines().lookup(".virtual-flow");var visible=flow.localToScene(flow.getBoundsInLocal());
                    check(bounds.getMaxY()<=visible.getMaxY()+1,"Complete first record fits inside the table");
                    check(label.getHeight()+1>=label.prefHeight(label.getWidth()),"Multiline description is not vertically clipped");
                    var viewport=pane.lookup(".viewport");var outer=viewport.localToScene(viewport.getBoundsInLocal());
                    check(bounds.getMinY()>=outer.getMinY()-1 && bounds.getMaxY()<=outer.getMaxY()+1,"Complete first record is visible in the outer work viewport");
                }
                check(found,"Rendered first product exists");snapshot("history-refund-first-record-"+size[0]);return null;});
        }
    }
    @SuppressWarnings("unchecked") private static TableView<SaleSummary> sales() throws Exception {return field("salesTable",TableView.class);}
    @SuppressWarnings("unchecked") private static TableView<SaleLineHistory> lines() throws Exception {return field("saleLinesTable",TableView.class);}
    private static TableView<?> pending() throws Exception {return field("pendingRefundTable",TableView.class);}
    private static TextField quantity() throws Exception {return field("refundQuantityField",TextField.class);}
    private static CheckBox restock() throws Exception {return field("restockCheckBox",CheckBox.class);}
    private static void chooseSale(long id) throws Exception {var table=sales();table.getSelectionModel().select(table.getItems().stream().filter(value->value.id()==id).findFirst().orElseThrow());}
    private static <T>T field(String name,Class<T> type) throws Exception {var member=controller.getClass().getDeclaredField(name);member.setAccessible(true);return type.cast(member.get(controller));}
    private static Object cachedController(String name) throws Exception {var member=App.class.getDeclaredField("views");member.setAccessible(true);var view=((Map<?,?>)member.get(null)).get(name);var accessor=view.getClass().getDeclaredMethod("controller");accessor.setAccessible(true);return accessor.invoke(view);}
    private static void invoke(String name) throws Exception {var method=controller.getClass().getDeclaredMethod(name);method.setAccessible(true);method.invoke(controller);}
    private static void respond(boolean... answers) {respondAt(answers,0);}
    private static void respondAt(boolean[] answers,int index) {
        Platform.runLater(() -> {
            for(Window window:List.copyOf(Window.getWindows())) if(window instanceof Stage dialog && dialog.isShowing() && dialog.getScene().getRoot() instanceof DialogPane pane) {
                var data=answers[index]?ButtonBar.ButtonData.OK_DONE:ButtonBar.ButtonData.CANCEL_CLOSE;
                var type=pane.getButtonTypes().stream().filter(value->value.getButtonData()==data).findFirst().orElseThrow();
                ((Button)pane.lookupButton(type)).fire();if(index+1<answers.length)respondAt(answers,index+1);return;
            }
            throw new AssertionError("Expected a confirmation dialog");
        });
    }
    private static long refundCount() throws Exception {try(var connection=DatabaseManager.getConnection();var query=connection.createStatement();var result=query.executeQuery("SELECT COUNT(*) FROM refund")){result.next();return result.getLong(1);}}
    private static void snapshot(String name) throws Exception {Files.createDirectories(OUTPUT);check(Math.abs(stage.getScene().getWidth()-root.getLayoutBounds().getWidth())<1,"Root matches scene width");var shot=stage.getScene().snapshot(null);int width=(int)shot.getWidth(),height=(int)shot.getHeight();var image=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<height;y++)for(int x=0;x<width;x++)image.setRGB(x,y,shot.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(image,"png",OUTPUT.resolve(name+".png").toFile());}
    private static <T>T fx(Callable<T> action) throws Exception {var task=new FutureTask<T>(action);Platform.runLater(task);return task.get(30,TimeUnit.SECONDS);}
    private static void check(boolean condition,String message) {if(!condition)throw new AssertionError(message);}
}