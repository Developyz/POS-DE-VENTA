package pos.service;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pos.database.DatabaseManager;
import pos.model.*;
import pos.repository.*;

class ReceiptReviewTest {
    @BeforeAll static void initialize() { DatabaseManager.initialize(); }
    private final ReceiptImportService service=new ReceiptImportService();
    private final Category category=new Category(1,"Postres",true,"fas-tag","#446688");
    private ReceiptProductDraft draft(boolean selected,String name,long categoryId,SaleUnit unit,String price) {
        return new ReceiptProductDraft(selected,name,categoryId,unit,price);
    }
    @Test void exactIdentityIncludesInactiveProductsButRespectsOtherCategoriesAndUnits() {
        var product=new Product(10,1,"Yogur natural",SaleUnit.UNIT,new BigDecimal("5000"),null,false);
        var snapshot=new ReceiptCatalogSnapshot(List.of(product),List.of(category,new Category(2,"Salados",true,"fas-tag","#446688")));
        var reviews=service.review(List.of(draft(true," YOGUR NATURAL ",1,SaleUnit.UNIT,"6000"),
                draft(true,"Yogur natural",2,SaleUnit.UNIT,"6000"),draft(true,"Yogur natural",1,SaleUnit.WEIGHT,"6000")),snapshot);
        assertFalse(reviews.get(0).valid());assertTrue(reviews.get(0).catalogMatch().contains("inactivo"));
        assertTrue(reviews.get(1).valid());assertTrue(reviews.get(2).valid());
    }
    @Test void selectedDuplicatesMarkBothRowsAndUncheckedRowsDoNotBlockOthers() {
        var snapshot=new ReceiptCatalogSnapshot(List.of(),List.of(category));
        var first=draft(true,"Yogur",1,SaleUnit.UNIT,"5000");
        var repeated=draft(true,"yogur",1,SaleUnit.UNIT,"5000");
        var reviews=service.review(List.of(first,repeated,draft(false,"",0,null,"")),snapshot);
        assertTrue(reviews.get(0).errors().stream().anyMatch(error -> error.contains("[1, 2]")));
        assertTrue(reviews.get(1).errors().stream().anyMatch(error -> error.contains("Repetido")));
        reviews=service.review(List.of(first,draft(false,"yogur",1,SaleUnit.UNIT,"5000")),snapshot);
        assertTrue(reviews.get(0).valid());assertTrue(reviews.get(1).valid());
    }
    @Test void fieldRulesCatchLengthInactiveCategoryAndMoneyLimitsBeforeSave() {
        var inactive=new Category(2,"Inactiva",false,"fas-tag","#446688");
        var snapshot=new ReceiptCatalogSnapshot(List.of(),List.of(category,inactive));
        var reviews=service.review(List.of(draft(true,"x".repeat(101),2,null,"0"),
                draft(true,"Yogur",1,SaleUnit.UNIT,"9223372036854775808"),
                draft(true,"Yogur",1,SaleUnit.WEIGHT,"12.5")),snapshot);
        assertEquals(4,reviews.get(0).errors().size());assertFalse(reviews.get(1).valid());assertFalse(reviews.get(2).valid());
        assertThrows(ValidationException.class,()->ProductRules.validateFields(new Product(0,1,"x".repeat(101),SaleUnit.UNIT,BigDecimal.ONE,null,true)));
    }
    @Test void aCatalogueChangeAfterPreviewIsReportedByRowWithoutPartialWrites() throws Exception {
        var categories=new CategoryRepository();var categoryService=new CategoryService(categories);
        var created=categoryService.createCategory("Review "+System.nanoTime(),"fas-tag","#446688");
        String name="Existing after preview "+System.nanoTime();
        var existing=draft(true,name,created.id(),SaleUnit.UNIT,"5000");
        var fresh=draft(true,"Fresh "+System.nanoTime(),created.id(),SaleUnit.UNIT,"5000");
        var snapshot=service.catalogSnapshot();assertTrue(service.review(List.of(fresh,existing),snapshot).stream().allMatch(ReceiptRowReview::valid));
        new ProductService(new ProductRepository(),categories).createProduct(new Product(0,created.id(),name,SaleUnit.UNIT,BigDecimal.valueOf(5000),null,true));
        long before=count();
        var error=assertThrows(ReceiptReviewException.class,()->service.saveReviewed(List.of(fresh,existing)));
        assertTrue(error.getMessage().contains("Fila 2"));assertTrue(error.reviews().get(0).valid());assertFalse(error.reviews().get(1).valid());
        assertEquals(before,count());assertTrue(error.snapshot().products().stream().anyMatch(product -> product.name().equals(name)));
    }
    private long count() throws Exception {
        try(var connection=DatabaseManager.getConnection();var statement=connection.createStatement();var result=statement.executeQuery("SELECT COUNT(*) FROM product")) {
            assertTrue(result.next());return result.getLong(1);
        }
    }
}
