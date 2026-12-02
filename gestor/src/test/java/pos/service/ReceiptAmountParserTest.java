package pos.service;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
class ReceiptAmountParserTest {
    private final ReceiptAmountParser parser=new ReceiptAmountParser();
    @Test void extractsUnitCostQuantityAndTotalWithoutUsingTaxAsPrice() {
        var value=parser.unitPriceLine("PU: 2,000 10 10% 20,000");
        assertEquals(2000L,value.unitCost());assertEquals(new BigDecimal("10"),value.quantity());assertEquals(20000L,value.total());assertTrue(value.consistent());
        var dotted=parser.unitPriceLine("P.U.: 24.500 1 10 % 24.500");assertEquals(24500L,dotted.unitCost());assertTrue(dotted.consistent());
    }
    @Test void flagsMisreadTaxAndInconsistentTotals() {
        var inferred=parser.unitPriceLine("pl: 2,700 10 108 27,000");
        assertEquals(2700L,inferred.unitCost());assertEquals(27000L,inferred.total());assertTrue(inferred.consistent());assertTrue(inferred.note().contains("intermedia"));
        var joined=parser.unitPriceLine("> a24,500 1 1 24,500");assertEquals(24500L,joined.unitCost());assertTrue(joined.consistent());
        var bad=parser.unitPriceLine("PU: 7,000 10 10% 20,000");assertFalse(bad.consistent());assertTrue(bad.note().contains("No coincide"));
    }
    @Test void ambiguousOrMissingPricesStayUnavailableRatherThanBecomingZero() {
        assertNull(parser.unitPriceLine("PU: 2,50 10 25").unitCost());
        assertNull(parser.unitPriceLine("PU: 2,000 10").total());
        assertNull(parser.unitPriceLine(null).unitCost());
        assertThrows(IllegalArgumentException.class,()->ReceiptAmountParser.amount("2,50"));
        assertThrows(ArithmeticException.class,()->ReceiptAmountParser.amount("9223372036854775808"));
    }
    @Test void supportsInlineAmountsOnlyWhenMultiplicationAgrees() {
        var value=parser.inline("YOGUR NATURAL    6    8000    48000");assertEquals(8000L,value.unitCost());assertEquals(48000L,value.total());assertTrue(value.consistent());
        assertNull(parser.inline("YOGUR NATURAL    6    8000    50000").unitCost());
    }
    @Test void wholeGuaraniAmountsMayHaveExplicitZeroCentsButNeverRoundFractions() {
        assertEquals(2000,ReceiptAmountParser.amount("2.000,00"));
        assertEquals(2000,ReceiptAmountParser.amount("2,000.00"));
        assertEquals(2000,ReceiptAmountParser.amount("2000,00"));
        assertThrows(IllegalArgumentException.class,()->ReceiptAmountParser.amount("2.000,50"));
        assertThrows(IllegalArgumentException.class,()->ReceiptAmountParser.amount("2.000,000"));
        var row=parser.unitPriceLine("P.U.: 2.000,00 10 10% 20.000,00");
        assertEquals(2000L,row.unitCost());assertEquals(20000L,row.total());assertTrue(row.consistent());
    }
    @Test void inlineTaxPercentageDoesNotBecomePurchaseCostOrQuantity() {
        var row=parser.inline("YOGUR NATURAL 140 GR    10    2.000    10%    20.000");
        assertEquals(new BigDecimal("10"),row.quantity());assertEquals(2000L,row.unitCost());assertEquals(20000L,row.total());assertTrue(row.consistent());
    }
    @Test void unmarkedTaxAndAmbiguousExtraColumnsNeverShiftIntoPurchaseCost() {
        var ambiguous=parser.inline("YOGUR NATURAL    10    2000    10    20000");
        assertNull(ambiguous.unitCost());assertNull(ambiguous.quantity());assertTrue(ambiguous.note().contains("ambiguo"));
        assertNull(parser.inline("YOGUR    140    10    2000    20000").unitCost());
        assertThrows(IllegalArgumentException.class,()->ReceiptAmountParser.amount("2.000.00"));
        assertThrows(IllegalArgumentException.class,()->ReceiptAmountParser.amount("2,000,00"));
        assertEquals(2000L,parser.inline("YOGUR 140 GR    10    2000    20000").unitCost());
    }
}
