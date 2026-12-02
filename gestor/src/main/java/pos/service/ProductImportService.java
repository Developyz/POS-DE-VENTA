package pos.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.NumberToTextConverter;
import pos.model.*;
import pos.repository.*;

public class ProductImportService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ProductService productService;

    public ProductImportService() { this(new ProductRepository(), new CategoryRepository()); }
    public ProductImportService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
        this.productService = new ProductService(products, categories);
    }

    private static String normalized(String value) {
        return Normalizer.normalize(value.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public ProductImportPreview preview(Path path) { return preview(path, (done, total) -> { }); }

    public ProductImportPreview preview(Path path, java.util.function.BiConsumer<Integer, Integer> progress) {
        try {
            checkCancelled();
            if (Files.size(path) > 10 * 1024 * 1024) { throw new ValidationException("El archivo no puede superar 10 MB"); }
            try (var workbook = WorkbookFactory.create(path.toFile(), null, true)) {
                checkCancelled();
                if (workbook.getNumberOfSheets() == 0) { throw new ValidationException("El archivo no tiene hojas"); }
                Sheet sheet = workbook.getSheet("Productos");
                if (sheet == null) { sheet = workbook.getSheetAt(0); }
                if (sheet.getLastRowNum() > 5000) { throw new ValidationException("La hoja admite hasta 5000 filas de productos"); }
                Row header = sheet.getRow(0);
                String[] expected = {"NOMBRE", "CATEGORIA", "MODALIDAD", "PRECIO"};
                for (int index = 0; index < expected.length; index++) {
                    if (header == null || !normalized(text(header.getCell(index))).equals(expected[index])) {
                        throw new ValidationException("Usa los encabezados de la plantilla: Nombre, Categoria, Modalidad, Precio");
                    }
                }
                var categoryMap = new HashMap<String, List<Category>>();
                for (Category category : categories.findAll()) {
                    categoryMap.computeIfAbsent(normalized(category.name()), key -> new ArrayList<>()).add(category);
                }
                var known = new HashSet<String>();
                for (Product product : products.findByName("", false)) { known.add(ProductRepository.importKey(product)); }
                var rows = new ArrayList<ProductImportRow>();
                for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                    checkCancelled(); progress.accept(index, sheet.getLastRowNum()); checkCancelled();
                    Row row = sheet.getRow(index);
                    if (row == null) { continue; }
                    String[] values = new String[4];
                    for (int column = 0; column < 4; column++) { values[column] = text(row.getCell(column)); }
                    boolean empty = true;
                    for (Cell cell : row) { if (!text(cell).isBlank()) { empty = false; break; } }
                    if (empty) { continue; }
                    Product product = null;
                    String error = "";
                    try {
                        for (Cell cell : row) {
                            if (cell.getColumnIndex() >= 4 && !text(cell).isBlank()) {
                                throw new ValidationException("Hay datos en columnas adicionales. Usa solo las cuatro columnas de la plantilla.");
                            }
                        }
                        for (int column = 0; column < 4; column++) {
                            Cell cell = row.getCell(column);
                            if (cell != null && cell.getCellType() != CellType.STRING
                                    && cell.getCellType() != CellType.NUMERIC && cell.getCellType() != CellType.BLANK) {
                                throw new ValidationException("Usa valores directos, sin formulas, errores ni valores logicos");
                            }
                            if (column < 3 && cell != null && cell.getCellType() == CellType.NUMERIC) {
                                throw new ValidationException("Nombre, categoria y modalidad deben ser texto");
                            }
                        }
                        var matches = categoryMap.getOrDefault(normalized(values[1]), List.of());
                        if (matches.size() != 1 || !matches.get(0).active()) {
                            throw new ValidationException("La categoria debe existir, estar activa y no ser ambigua");
                        }
                        SaleUnit unit = switch (normalized(values[2])) {
                            case "UNIDAD", "POR UNIDAD", "UNIT" -> SaleUnit.UNIT;
                            case "PESO", "POR PESO", "WEIGHT" -> SaleUnit.WEIGHT;
                            default -> throw new ValidationException("Modalidad: usa Unidad o Peso");
                        };
                        BigDecimal price = price(row.getCell(3));
                        product = new Product(0, matches.get(0).id(), values[0].strip(), unit,
                                unit == SaleUnit.UNIT ? price : null, unit == SaleUnit.WEIGHT ? price : null, true);
                        productService.validateNewProduct(product);
                        if (!known.add(ProductRepository.importKey(product))) {
                            throw new ValidationException("Producto repetido en el archivo o en el catalogo (nombre, categoria y modalidad)");
                        }
                    } catch (ValidationException exception) { error = exception.getMessage(); }
                    rows.add(new ProductImportRow(index + 1, values[0], values[1], values[2], values[3], product, error));
                }
                if (rows.isEmpty()) { throw new ValidationException("El archivo no contiene productos"); }
                checkCancelled(); return new ProductImportPreview(rows);
            }
        } catch (java.util.concurrent.CancellationException exception) { throw exception; }
        catch (ValidationException exception) { throw exception; }
        catch (IOException | RuntimeException exception) {
            throw new ValidationException("No se pudo leer el Excel. Usa un archivo .xlsx o .xls valido, sin contrasena.");
        }
    }

    private static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) { throw new java.util.concurrent.CancellationException("Lectura cancelada"); }
    }

    private static String text(Cell cell) {
        if (cell == null) { return ""; }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().strip();
            case NUMERIC -> NumberToTextConverter.toText(cell.getNumericCellValue());
            case BLANK -> "";
            default -> "[Valor no admitido]";
        };
    }

    private static BigDecimal price(Cell cell) {
        if (cell == null) { throw new ValidationException("El precio es obligatorio"); }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            throw new ValidationException("El precio no puede ser una fecha");
        }
        if (cell.getCellType() == CellType.NUMERIC && Math.abs(cell.getNumericCellValue()) >= 1e15) {
            throw new ValidationException("Para precios de mas de 15 cifras, usa una celda de texto");
        }
        String value = text(cell);
        try {
            // Numeric Excel cells can contain a decimal representation such as 5000.0.
            BigDecimal result = new BigDecimal(value);
            if (cell.getCellType() == CellType.STRING && !value.matches("[0-9]+")) {
                throw new NumberFormatException();
            }
            if (result.signum() <= 0) { throw new NumberFormatException(); }
            result.longValueExact();
            return result;
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new ValidationException("Precio: usa guaranies enteros positivos, sin simbolos ni separadores");
        }
    }

    public int importPreview(ProductImportPreview preview) {
        if (preview == null || !preview.canImport()) { throw new ValidationException("Corrige los errores del archivo antes de importar"); }
        return productService.importProducts(preview.rows().stream().map(ProductImportRow::product).toList());
    }
}
