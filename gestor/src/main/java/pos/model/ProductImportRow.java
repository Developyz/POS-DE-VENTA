package pos.model;

public record ProductImportRow(int rowNumber, String name, String category,
        String modality, String price, Product product, String error) {
    public boolean valid() { return error == null || error.isBlank(); }
}
