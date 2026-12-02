package pos.model;

import java.text.NumberFormat;
import java.util.Locale;

public final class StockAmounts {
    private StockAmounts() { }
    public static String format(Long amount, SaleUnit unit) {
        if (amount == null) return "Sin registrar";
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-PY")).format(amount)
                + (unit == SaleUnit.UNIT ? " und." : " g");
    }
}
