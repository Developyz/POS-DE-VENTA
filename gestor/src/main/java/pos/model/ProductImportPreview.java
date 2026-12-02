package pos.model;

import java.util.List;

public record ProductImportPreview(List<ProductImportRow> rows) {
    public ProductImportPreview { rows = List.copyOf(rows); }
    public long errorCount() { return rows.stream().filter(row -> !row.valid()).count(); }
    public boolean canImport() { return !rows.isEmpty() && errorCount() == 0; }
}
