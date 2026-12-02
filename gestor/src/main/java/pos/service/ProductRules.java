package pos.service;

import java.math.BigDecimal;
import pos.model.*;

/** Field rules shared by manual input and receipt review, without database access. */
public final class ProductRules {
    private ProductRules() { }
    public static void validateFields(Product product) {
        if (product == null) { throw new ValidationException("Los datos del producto son obligatorios"); }
        validateName(product.name());
        if (product.categoryId() <= 0) { throw new ValidationException("Selecciona una categoría"); }
        if (product.saleUnit() == null) { throw new ValidationException("Selecciona la modalidad de venta"); }
        if (product.saleUnit() == SaleUnit.UNIT) {
            validatePrice(product.unitPrice());
            if (product.pricePerKg() != null) { throw new ValidationException("Un producto por unidad no admite precio por kilogramo"); }
        } else {
            validatePrice(product.pricePerKg());
            if (product.unitPrice() != null) { throw new ValidationException("Un producto por peso no admite precio unitario"); }
        }
    }
    public static void validateName(String name) {
        if (name == null || name.strip().isEmpty()) { throw new ValidationException("Completa el nombre del producto"); }
        if (name.strip().length() > 100) { throw new ValidationException("El nombre no puede superar 100 caracteres"); }
    }
    public static void validatePrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) { throw new ValidationException("El precio de venta debe ser mayor que cero"); }
        try { price.longValueExact(); }
        catch (ArithmeticException exception) { throw new ValidationException("El precio debe ser un importe entero en guaraníes dentro del límite permitido"); }
    }
    public static BigDecimal receiptPrice(String text) {
        if (text == null || !text.strip().matches("[0-9]+")) { throw new ValidationException("Completa el precio de venta en guaraníes enteros"); }
        var price = new BigDecimal(text.strip()); validatePrice(price); return price;
    }
}
