package pos.model;

/** Normalized bounds within the image currently displayed to the operator. */
public record ReceiptRegion(double left, double top, double right, double bottom) {
    public ReceiptRegion {
        if (!Double.isFinite(left) || !Double.isFinite(top) || !Double.isFinite(right) || !Double.isFinite(bottom)
                || left < 0 || top < 0 || right > 1 || bottom > 1 || right - left < 0.01 || bottom - top < 0.01) {
            throw new IllegalArgumentException("Selecciona un rectangulo valido dentro de la foto");
        }
    }
}
