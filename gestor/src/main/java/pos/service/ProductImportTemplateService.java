package pos.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import pos.repository.CategoryRepository;

public class ProductImportTemplateService {
    public void save(Path path) throws IOException {
        var categories = new CategoryRepository().findAll().stream().filter(category -> category.active()).toList();
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Productos");
            var headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var font = workbook.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            var header = sheet.createRow(0); header.setHeightInPoints(28);
            String[] titles = {"Nombre", "Categoria", "Modalidad", "Precio"};
            int[] widths = {38, 26, 18, 24};
            for (int column = 0; column < titles.length; column++) {
                var cell = header.createCell(column); cell.setCellValue(titles[column]); cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(column, widths[column] * 256);
            }
            sheet.createFreezePane(0, 1);
            var priceStyle = workbook.createCellStyle();
            priceStyle.setDataFormat(workbook.createDataFormat().getFormat("0"));
            sheet.setDefaultColumnStyle(3, priceStyle);
            var helper = sheet.getDataValidationHelper();
            var mode = helper.createValidation(helper.createExplicitListConstraint(new String[]{"Unidad", "Peso"}), new CellRangeAddressList(1, 5000, 2, 2));
            mode.setShowErrorBox(true); mode.createErrorBox("Modalidad", "Selecciona Unidad o Peso"); sheet.addValidationData(mode);
            var price = helper.createValidation(helper.createIntegerConstraint(DataValidationConstraint.OperatorType.BETWEEN, "1", "999999999999999"), new CellRangeAddressList(1, 5000, 3, 3));
            price.setShowErrorBox(true); price.createErrorBox("Precio", "Usa guaranies enteros positivos"); sheet.addValidationData(price);
            var help = workbook.createSheet("Ayuda");
            String[] notes = {
                "COMO IMPORTAR PRODUCTOS",
                "Completa la hoja Productos desde la fila 2. Una fila por producto.",
                "Nombre: obligatorio, hasta 100 caracteres.",
                "Categoria: selecciona una categoria activa existente en el POS.",
                "Modalidad: Unidad o Peso. Peso significa precio por kilogramo.",
                "Precio: guaranies enteros positivos. Ejemplo: 25000, sin puntos ni simbolos.",
                "No uses formulas. Los productos se crean activos.",
                "Se rechazan repetidos por nombre, categoria y modalidad, incluso inactivos.",
                "El archivo crea productos nuevos. No actualiza precios de productos existentes.",
                "El POS muestra una vista previa. Si hay errores, corrige el archivo y vuelve a cargarlo.",
                "Si una fila falla, no se guarda ningun producto del lote.",
                "Limites: 5000 productos y 10 MB. Formatos: .xlsx o .xls.",
                "Ejemplo por unidad: Sandwich de pollo / Salados / Unidad / 12000",
                "Ejemplo por peso: Torta de chocolate / Postres / Peso / 45000"
            };
            for (int index = 0; index < notes.length; index++) {
                var row = help.createRow(index); row.createCell(2).setCellValue(notes[index]); row.setHeightInPoints(24);
            }
            help.getRow(0).createCell(0).setCellValue("Categorias activas");
            for (int index = 0; index < categories.size(); index++) {
                var row = help.getRow(index + 1); if (row == null) { row = help.createRow(index + 1); }
                row.createCell(0).setCellValue(categories.get(index).name());
            }
            help.setColumnWidth(0, 28 * 256); help.setColumnWidth(1, 3 * 256); help.setColumnWidth(2, 110 * 256);
            if (!categories.isEmpty()) {
                var range = workbook.createName(); range.setNameName("CategoriasActivas");
                range.setRefersToFormula("Ayuda!$A$2:$A$" + (categories.size() + 1));
                var validation = helper.createValidation(helper.createFormulaListConstraint("CategoriasActivas"), new CellRangeAddressList(1, 5000, 1, 1));
                validation.setShowErrorBox(true); validation.createErrorBox("Categoria", "Selecciona una categoria de la lista"); sheet.addValidationData(validation);
            }
            try (var output = Files.newOutputStream(path)) { workbook.write(output); }
        }
    }
}
