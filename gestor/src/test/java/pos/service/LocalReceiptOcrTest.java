package pos.service;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import java.math.BigDecimal;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.*;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;

class LocalReceiptOcrTest {
    @TempDir Path directory;
    @BeforeAll static void setup() { DatabaseManager.initialize(); }
    private Path syntheticTicket() throws Exception {
        var image = new BufferedImage(1500, 650, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE); graphics.fillRect(0,0,1500,650);
            graphics.setColor(Color.BLACK); graphics.setFont(new Font("Monospaced", Font.PLAIN, 36));
            graphics.drawString("PROVEEDOR DE PRUEBA",50,70);
            graphics.drawString("YOGUR NATURAL    6    8000    48000",50,160);
            graphics.drawString("GALLETAS AVENA   2    5000    10000",50,240);
            graphics.drawString("TOTAL 58000",50,350);
        } finally { graphics.dispose(); }
        Path path = directory.resolve("synthetic.png"); ImageIO.write(image,"png",path.toFile()); return path;
    }
    @Test @EnabledOnOs(OS.WINDOWS) @Timeout(60)
    void realBundledOcrReadsSpanishModelWithoutRemoteService() throws Exception {
        var scan = new LocalReceiptOcrService().read(syntheticTicket(),0);
        assertTrue(scan.text().toUpperCase().contains("YOGUR"), scan.text());
        assertTrue(scan.text().contains("48000"), scan.text());
        assertFalse(scan.candidates().isEmpty()); assertTrue(scan.previewPng().length > 100);
        assertTrue(scan.candidates().stream().noneMatch(row -> row.sourceLine().startsWith("TOTAL")));
    }
    @Test @EnabledOnOs(OS.WINDOWS) @Timeout(60)
    void blankImageKeepsPreviewWithoutSuggestingProducts() throws Exception {
        var image = new BufferedImage(600,400,BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try { graphics.setColor(Color.WHITE); graphics.fillRect(0,0,600,400); } finally { graphics.dispose(); }
        Path path = directory.resolve("blank.png"); ImageIO.write(image,"png",path.toFile());
        var scan = new LocalReceiptOcrService().read(path,0);
        assertTrue(scan.text().isBlank()); assertTrue(scan.candidates().isEmpty()); assertTrue(scan.previewPng().length > 0);
    }
    @Test void rotatesAndRejectsUnsupportedImages() throws Exception {
        var service = new LocalReceiptOcrService();
        var rotated = service.prepare(syntheticTicket(),1); assertEquals(650,rotated.getWidth()); assertEquals(1500,rotated.getHeight());
        Path bad=directory.resolve("bad.jpg");Files.writeString(bad,"not an image");
        assertThrows(ValidationException.class,()->service.prepare(bad,0));
        var image=new BufferedImage(10,10,BufferedImage.TYPE_INT_RGB);Path gif=directory.resolve("image.gif");ImageIO.write(image,"gif",gif.toFile());
        assertThrows(ValidationException.class,()->service.prepare(gif,0));
    }
    @Test void candidateTextKeepsSourceAndDoesNotInferSalePrices() {
        var candidates=new ReceiptImportService().candidates("RUC 12345\nFecha 27/11/2026\nYOGUR NATURAL 1L    6    8000    48000\nTOTAL 48000");
        assertEquals(1,candidates.size());assertEquals("YOGUR NATURAL 1L",candidates.getFirst().suggestedName());
        assertTrue(candidates.getFirst().sourceLine().contains("48000"));
    }
    @Test void productSectionExcludesSupplierMetadataPriceRowsAndMisreadSubtotals() {
        String text="EMPRESA MAYORISTA S.R.L.\nTRANSPORTE DE CARGA\nTel: 0982000000\n"
                +"Descripcion Cantidad IVA Total\ncode140 YOGUR VITAL LIGHT 140 GR.\nPU: 2,000 10 10% 20,000\n"
                +"null YOGUR FORTIVITAM BOT 1806\n\nol): 2,700 10 10% 27,000\n"
                +"7840000000013 LECHE POLVO ENT BOL 400 GR\nPU: 24,500 1 10% 24,500\n"
                +"A bacAR 6\n\nsz 7 1,50\nSub tota! es IVA\nOriginal - Cliente\nTelefono 0982000000";
        var rows=new ReceiptImportService().candidates(text);
        assertEquals(3,rows.size());
        assertTrue(rows.get(0).suggestedName().startsWith("YOGUR"));
        assertTrue(rows.get(1).suggestedName().startsWith("YOGUR"));
        assertTrue(rows.get(2).suggestedName().startsWith("LECHE"));
    }
    @Test void imperfectDescriptionHeaderDoesNotStripProductPresentationAsIfItWereAPrice() {
        var rows=new ReceiptImportService().candidates("nescripcion Cantidad IVA Total\nYOGUR BOT 1806\nPU: 2,700 10 10% 27,000\nSubtotal 27000");
        assertEquals(1,rows.size());assertTrue(rows.getFirst().suggestedName().endsWith("1806"));
        assertEquals(2700L,rows.getFirst().amounts().unitCost());
    }
    private long count() throws Exception {
        try(var connection=DatabaseManager.getConnection();var statement=connection.createStatement();var result=statement.executeQuery("SELECT COUNT(*) FROM product")) {
            assertTrue(result.next());return result.getLong(1);
        }
    }
    @Test void noRowsSelectedAndMissingSalePriceDoNotWriteProducts() throws Exception {
        var service=new ReceiptImportService(); long before=count();
        assertThrows(ValidationException.class,()->service.saveReviewed(List.of(new ReceiptProductDraft(false,"Yogur",0,null,""))));
        assertThrows(ValidationException.class,()->service.saveReviewed(List.of(new ReceiptProductDraft(true,"Yogur",0,null,""))));
        assertEquals(before,count());
    }
    @Test void reviewedProductsUseOwnSalePriceAndAtomicDuplicateProtection() throws Exception {
        var category=new CategoryService(new CategoryRepository()).createCategory("Receipt " + System.nanoTime(),"fas-tag","#446688");
        String name="Receipt product " + System.nanoTime();
        var draft=new ReceiptProductDraft(true,name,category.id(),SaleUnit.UNIT,"12000");
        var service=new ReceiptImportService();long before=count();
        assertEquals(1,service.saveReviewed(List.of(draft,new ReceiptProductDraft(false,"Ignored",0,null,""))));
        assertEquals(before+1,count());assertEquals(BigDecimal.valueOf(12000),new ProductRepository().findByName(name,false).getFirst().unitPrice());
        var fresh=new ReceiptProductDraft(true,"New first " + System.nanoTime(),category.id(),SaleUnit.WEIGHT,"45000");
        assertThrows(ReceiptReviewException.class,()->service.saveReviewed(List.of(fresh,draft)));
        assertEquals(before+1,count());
    }
    @Test void matchingCatalogDoesNotModifyExistingProduct() throws Exception {
        var categories=new CategoryService(new CategoryRepository());var category=categories.createCategory("Match " + System.nanoTime(),"fas-tag","#446688");
        String name="Yogur match " + System.nanoTime();
        new ProductService(new ProductRepository(),new CategoryRepository()).createProduct(new Product(0,category.id(),name,SaleUnit.UNIT,BigDecimal.valueOf(5000),null,true));
        long before=count();var candidates=new ReceiptImportService().candidates(name+"    6    48000");
        assertTrue(candidates.getFirst().catalogMatch().contains("ya existe"));assertEquals(before,count());
        assertEquals(BigDecimal.valueOf(5000),new ProductRepository().findByName(name,false).getFirst().unitPrice());
    }
    @Test void damagedDescriptionHeaderStillSeparatesProductsFromSupplierMetadata() {
        String text="EMPRESA MAYORISTA 99 100 9900\nneecr incion Cantidad Iva Total\nYOGUR 140 GR\nPU: 2,000 10 10% 20,000\nYOGUR BOT 180G\nPU: 2,700 10 10% 27,000\nLECHE POLVO 400 GR\nPU: 24,500 1 10% 24,500\nSub totales IVA\nOTRO TEXTO 10 10 100";
        var rows=new ReceiptImportService().candidates(text);assertEquals(3,rows.size());
        assertEquals(List.of(2000L,2700L,24500L),rows.stream().map(row->row.amounts().unitCost()).toList());
    }
}
