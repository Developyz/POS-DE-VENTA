package pos.service;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import pos.database.DatabaseManager;

class ReceiptPhotoReviewTest {
    @Test @EnabledIfSystemProperty(named="ocr.sample", matches=".+")
    void readsLocalSampleForManualComparison() throws Exception {
        DatabaseManager.initialize();
        var service = new LocalReceiptOcrService();
        pos.model.ReceiptScan result;
        if (System.getProperty("ocr.region") != null) {
            var bounds = System.getProperty("ocr.region").split(",");
            var source = service.prepare(Path.of(System.getProperty("ocr.sample")),0);
            var png = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(source,"png",png);
            result=service.readRegion(png.toByteArray(),new pos.model.ReceiptRegion(Double.parseDouble(bounds[0]),Double.parseDouble(bounds[1]),Double.parseDouble(bounds[2]),Double.parseDouble(bounds[3])));
        } else { result = service.read(Path.of(System.getProperty("ocr.sample")),0); }
        if(System.getProperty("ocr.psm")!=null) {
            var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(result.previewPng()));
            var engine=new net.sourceforge.tess4j.Tesseract();engine.setDatapath(System.getProperty("ocr.datapath","target/classes/ocr"));engine.setLanguage("spa");engine.setOcrEngineMode(1);
            engine.setPageSegMode(Integer.parseInt(System.getProperty("ocr.psm")));
            engine.setVariable("user_defined_dpi","300");engine.setVariable("thresholding_method",System.getProperty("ocr.threshold","0"));
            String recognized;
            if(Boolean.getBoolean("ocr.lines")) {
                var lines=engine.getWords(image,2);var outputText=new StringBuilder();engine.setPageSegMode(7);
                for(var line:lines) {
                    var box=line.getBoundingBox();int y=Math.max(0,box.y-5),bottom=Math.min(image.getHeight(),box.y+box.height+5);
                    if(bottom-y<8 || line.getText().isBlank()) {continue;}
                    var strip=image.getSubimage(0,y,image.getWidth(),bottom-y);
                    outputText.append(engine.doOCR(strip).strip()).append("\n");
                }
                recognized=outputText.toString();
            } else {recognized=engine.doOCR(image);}
            result=new pos.model.ReceiptScan(recognized,new ReceiptImportService().candidates(recognized),result.previewPng());
        }
        if(System.getProperty("ocr.expectedRows")!=null) { org.junit.jupiter.api.Assertions.assertEquals(Integer.parseInt(System.getProperty("ocr.expectedRows")),result.candidates().size(),result.text()); }
        if(System.getProperty("ocr.expectedCosts")!=null) {
            var expected=java.util.Arrays.stream(System.getProperty("ocr.expectedCosts").split(",")).map(Long::valueOf).toList();
            org.junit.jupiter.api.Assertions.assertEquals(expected,result.candidates().stream().map(row->row.amounts().unitCost()).toList(),result.text());
            org.junit.jupiter.api.Assertions.assertTrue(result.candidates().stream().allMatch(row->row.amounts().consistent()),result.text());
        }
        if(System.getProperty("ocr.expectedQuantities")!=null) {
            var expected=java.util.Arrays.stream(System.getProperty("ocr.expectedQuantities").split(",")).map(java.math.BigDecimal::new).toList();
            org.junit.jupiter.api.Assertions.assertEquals(expected,result.candidates().stream().map(row -> row.amounts().quantity()).toList(),result.text());
        }
        if(System.getProperty("ocr.expectedTotals")!=null) {
            var expected=java.util.Arrays.stream(System.getProperty("ocr.expectedTotals").split(",")).map(Long::valueOf).toList();
            org.junit.jupiter.api.Assertions.assertEquals(expected,result.candidates().stream().map(row -> row.amounts().total()).toList(),result.text());
        }
        Path output = Path.of("target", System.getProperty("ocr.report", "ocr-sample-review.txt"));
        Files.writeString(output, result.text()+"\n--- Propuestas ---\n"+result.candidates().stream().map(row -> row.suggestedName()+" | "+row.amounts()).collect(java.util.stream.Collectors.joining("\n")));
        Files.write(output.resolveSibling(output.getFileName()+".png"), result.previewPng());
        System.out.println("Proposed rows: " + result.candidates().size());
    }
}
