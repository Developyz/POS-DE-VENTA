package pos.model;

import java.math.BigDecimal;
public record ReceiptAmounts(BigDecimal quantity, Long unitCost, Long total, String note) {
    public boolean consistent() {
        return quantity != null && quantity.signum()>0 && unitCost != null && total != null
                && quantity.multiply(BigDecimal.valueOf(unitCost)).compareTo(BigDecimal.valueOf(total))==0;
    }
    public static ReceiptAmounts missing() { return new ReceiptAmounts(null,null,null,"Importes no identificados; revisar foto o texto"); }
}
