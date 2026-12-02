package pos.model;

public enum StockOperation {
    INITIAL("Conteo inicial"), ENTRY("Entrada de mercadería"), COUNT("Corregir con conteo físico"),
    LOSS("Pérdida o retiro"), RETURN("Devolución apta para vender");
    private final String label;
    StockOperation(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
