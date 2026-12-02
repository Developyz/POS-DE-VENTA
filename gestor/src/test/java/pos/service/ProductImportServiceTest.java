package pos.service;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;

class ProductImportServiceTest {
    @TempDir Path directory;
    private final ProductImportService service = new ProductImportService();
    @BeforeAll static void setup() { DatabaseManager.initialize(); }
    private String unique(String prefix) { return prefix + " " + UUID.randomUUID(); }
    private Path file(boolean legacy, Object[][] values) throws Exception {
        Path path = directory.resolve(UUID.randomUUID() + (legacy ? ".xls" : ".xlsx"));
        try (Workbook workbook = legacy ? new HSSFWorkbook() : new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Productos");
            String[] headers = {"Nombre", "Categoria", "Modalidad", "Precio"};
            Row header = sheet.createRow(0);
            for (int column = 0; column < 4; column++) { header.createCell(column).setCellValue(headers[column]); }
            for (int index = 0; index < values.length; index++) {
                Row row = sheet.createRow(index + 1);
                for (int column = 0; column < values[index].length; column++) {
                    Cell cell = row.createCell(column); Object value = values[index][column];
                    if (value instanceof Number number) { cell.setCellValue(number.doubleValue()); }
                    else if (value != null) { cell.setCellValue(value.toString()); }
                }
            }
            try (var output = Files.newOutputStream(path)) { workbook.write(output); }
        }
        return path;
    }
    private long count() throws Exception {
        try (var connection = DatabaseManager.getConnection(); var statement = connection.createStatement(); var result = statement.executeQuery("SELECT COUNT(*) FROM product")) {
            assertTrue(result.next()); return result.getLong(1);
        }
    }
    @Test void importsUnitAndWeightOnlyAfterConfirmation() throws Exception {
        String unitName = unique("Import unit"); String weightName = unique("Import weight");
        Path path = file(false, new Object[][]{{unitName,"Salados","Unidad",12000},{weightName,"Postres","Peso","45000"}});
        long before = count(); var preview = service.preview(path);
        assertTrue(preview.canImport()); assertEquals(before,count());
        assertEquals(2,service.importPreview(preview)); assertEquals(before+2,count());
        Product unit = new ProductRepository().findByName(unitName,false).getFirst();
        assertEquals(SaleUnit.UNIT,unit.saleUnit()); assertEquals(new BigDecimal("12000"),unit.unitPrice()); assertNull(unit.pricePerKg()); assertTrue(unit.active());
        Product weight = new ProductRepository().findByName(weightName,false).getFirst();
        assertEquals(SaleUnit.WEIGHT,weight.saleUnit()); assertEquals(new BigDecimal("45000"),weight.pricePerKg()); assertNull(weight.unitPrice());
        assertThrows(RepositoryException.class,()->service.importPreview(preview));
        assertEquals(before+2,count());
    }
    @Test void supportsLegacyXlsAndSkipsBlankRows() throws Exception {
        Path path = file(true,new Object[][]{{unique("Legacy"),"Juguetes","Unidad",5000},{null,null,null,null}});
        var preview = service.preview(path); assertEquals(1,preview.rows().size()); assertTrue(preview.canImport());
        assertEquals(1,service.importPreview(preview));
    }
    @Test void reportsErrorsWithExcelRowNumbersAndWritesNothing() throws Exception {
        Path path = file(false,new Object[][]{
            {unique("Valid"),"Salados","Unidad",1000},
            {"","Salados","Unidad",1000},
            {unique("Missing category"),"Does not exist","Peso",1000},
            {unique("Fraction"),"Salados","Unidad",1.5},
            {unique("Negative"),"Salados","Unidad",-1},
            {unique("Mode"),"Salados","Litros",1000},
            {unique("Text price"),"Salados","Unidad","5.000"},
            {unique("Overflow"),"Salados","Unidad","9223372036854775808"}
        });
        long before=count(); var preview=service.preview(path);
        assertEquals(7,preview.errorCount()); assertEquals(3,preview.rows().get(1).rowNumber());
        assertThrows(ValidationException.class,()->service.importPreview(preview)); assertEquals(before,count());
    }
    @Test void rejectsDuplicatesWithinFileAndAgainstExistingInactiveProducts() throws Exception {
        String name=unique("Duplicate");
        var preview=service.preview(file(false,new Object[][]{{name,"Salados","Unidad",1000},{name.toUpperCase(Locale.ROOT),"Salados","Unidad",2000}}));
        assertEquals(1,preview.errorCount());
        var single=service.preview(file(false,new Object[][]{{name,"Salados","Unidad",1000}}));service.importPreview(single);
        Product product=new ProductRepository().findByName(name,false).getFirst();new ProductRepository().setActive(product.id(),false);
        assertEquals(1,service.preview(file(false,new Object[][]{{name,"Salados","Unidad",2000}})).errorCount());
    }
    @Test void rejectsFormulaInsteadOfUsingCachedValues() throws Exception {
        Path path=file(false,new Object[][]{{unique("Formula"),"Salados","Unidad",1000}});
        try(var workbook=new XSSFWorkbook(path.toFile())) {
            workbook.getSheetAt(0).getRow(1).getCell(0).setCellFormula("CONCATENATE(\"Product\",\" formula\")");
            try(var output=Files.newOutputStream(directory.resolve("formula.xlsx"))) {workbook.write(output);}
        }
        var preview=service.preview(directory.resolve("formula.xlsx"));assertEquals(1,preview.errorCount());
    }
    @Test void rollsBackEarlierRowsIfLaterRowBecameDuplicate() throws Exception {
        String first=unique("Atomic first"), last=unique("Atomic last");
        var preview=service.preview(file(false,new Object[][]{{first,"Salados","Unidad",1000},{last,"Salados","Unidad",2000}}));
        service.importPreview(service.preview(file(false,new Object[][]{{last,"Salados","Unidad",2000}})));
        long before=count();assertThrows(RepositoryException.class,()->service.importPreview(preview));
        assertEquals(before,count());assertTrue(new ProductRepository().findByName(first,false).isEmpty());
    }
    @Test void rejectsStalePreviewIfCategoryWasDeactivated() throws Exception {
        var categories=new CategoryService(new CategoryRepository());var category=categories.createCategory(unique("Import category"),"fas-tag","#446688");
        var preview=service.preview(file(false,new Object[][]{{unique("Inactive cat"),category.name(),"Unidad",1000}}));
        categories.setCategoryActive(category.id(),false);long before=count();
        assertThrows(ValidationException.class,()->service.importPreview(preview));assertEquals(before,count());
    }
    @Test void templateHasBlankDataSheetAndValidCategoryAndModeLists() throws Exception {
        Path path=directory.resolve("template.xlsx");new ProductImportTemplateService().save(path);
        try(var workbook=new XSSFWorkbook(path.toFile())) {
            var sheet=workbook.getSheet("Productos");assertNotNull(sheet);assertEquals(0,sheet.getLastRowNum());
            assertEquals("Nombre",sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals(3,sheet.getDataValidations().size());assertNotNull(workbook.getName("CategoriasActivas"));
            assertNotNull(workbook.getSheet("Ayuda"));assertEquals(38*256,sheet.getColumnWidth(0));
        }
        assertThrows(ValidationException.class,()->service.preview(path));
    }
    @Test void rejectsMalformedFileAndWrongHeaders() throws Exception {
        Path bad=directory.resolve("bad.xlsx");Files.writeString(bad,"not an Excel workbook");
        assertThrows(ValidationException.class,()->service.preview(bad));
        Path path=file(false,new Object[][]{{unique("Header"),"Salados","Unidad",1000}});
        try(var workbook=new XSSFWorkbook(path.toFile())) {
            workbook.getSheetAt(0).getRow(0).getCell(0).setCellValue("Codigo");
            try(var output=Files.newOutputStream(directory.resolve("wrong.xlsx"))) {workbook.write(output);}
        }
        assertThrows(ValidationException.class,()->service.preview(directory.resolve("wrong.xlsx")));
    }
    @Test void previewReportsRealRowsAndCancelsBeforeAnyWrite() throws Exception {
        Path path=file(false,new Object[][]{{unique("Progress one"),"Salados","Unidad",1000},{unique("Progress two"),"Postres","Peso",2000}});
        var steps=new ArrayList<Integer>();long before=count();
        var preview=service.preview(path,(done,total) -> {assertEquals(2,total);steps.add(done);});
        assertTrue(preview.canImport());assertEquals(List.of(1,2),steps);assertEquals(before,count());
        try {
            assertThrows(java.util.concurrent.CancellationException.class,() -> service.preview(path,(done,total) -> Thread.currentThread().interrupt()));
        } finally {Thread.interrupted();}
        assertEquals(before,count());
        // Cancellation must close POI's workbook/file handle as well.
        Files.delete(path);assertFalse(Files.exists(path));
    }

}
