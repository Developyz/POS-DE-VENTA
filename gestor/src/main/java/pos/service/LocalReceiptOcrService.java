package pos.service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import pos.model.ReceiptScan;

public class LocalReceiptOcrService {
    private static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) { throw new java.util.concurrent.CancellationException("Lectura cancelada"); }
    }
    private static final long MAX_PIXELS = 20_000_000;

    public BufferedImage prepare(Path path, int quarterTurns) throws IOException {
        if (Files.size(path) > 20 * 1024 * 1024) { throw new ValidationException("La foto no puede superar 20 MB"); }
        BufferedImage source;
        try (var input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) { throw new ValidationException("No se pudo abrir la foto"); }
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) { throw new ValidationException("Usa una imagen JPG o PNG valida"); }
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("png") && !format.equals("jpeg") && !format.equals("jpg")) {
                    throw new ValidationException("Esta version admite fotos JPG y PNG");
                }
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS || width > 10000 || height > 10000) {
                    throw new ValidationException("La imagen es demasiado grande. Usa hasta 20 megapixeles y 10000 px por lado");
                }
                source = reader.read(0);
            } finally { reader.dispose(); }
        }
        int angle = Math.floorMod(quarterTurns, 4);
        int width = angle % 2 == 0 ? source.getWidth() : source.getHeight();
        int height = angle % 2 == 0 ? source.getHeight() : source.getWidth();
        var rotated = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rotated.createGraphics();
        try {
            graphics.setColor(Color.WHITE); graphics.fillRect(0, 0, width, height);
            switch (angle) {
                case 1 -> { graphics.translate(width, 0); graphics.rotate(Math.PI / 2); }
                case 2 -> { graphics.translate(width, height); graphics.rotate(Math.PI); }
                case 3 -> { graphics.translate(0, height); graphics.rotate(-Math.PI / 2); }
                default -> { }
            }
            graphics.drawImage(source, 0, 0, null);
        } finally { graphics.dispose(); }
        return rotated;
    }

    public ReceiptScan read(Path path, int quarterTurns) { return read(path, quarterTurns, true); }

    public ReceiptScan read(Path path, int quarterTurns, boolean detectPaper) {
        try {
            checkCancelled();
            BufferedImage image = prepare(path, quarterTurns);
            checkCancelled();
            if (detectPaper) { image = new ReceiptImageService().suggestPaperCrop(image); }
            return recognize(image, detectPaper);
        } catch (IOException exception) { throw new ValidationException("No se pudo abrir la foto"); }
    }
    public ReceiptScan readRegion(byte[] displayedPng, pos.model.ReceiptRegion region) {
        try {
            checkCancelled();
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(displayedPng));
            if (source == null) { throw new ValidationException("No se pudo abrir la imagen para recortar"); }
            return recognize(new ReceiptImageService().crop(source, region), false);
        } catch (IOException exception) { throw new ValidationException("No se pudo recortar la foto"); }
    }
    private ReceiptScan recognize(BufferedImage source, boolean locateTable) {
        Path directory = null;
        try {
            checkCancelled();
            BufferedImage image = new ReceiptImageService().improve(source);
            checkCancelled();
            directory = Files.createTempDirectory("pos-ocr-");
            try (var model = getClass().getResourceAsStream("/ocr/spa.traineddata")) {
                if (model == null) { throw new ValidationException("Falta el modelo OCR de espanol. Reinstala la aplicacion."); }
                Files.copy(model, directory.resolve("spa.traineddata"));
            }
            var engine = new Tesseract();
            engine.setDatapath(directory.toString()); engine.setLanguage("spa");
            engine.setOcrEngineMode(1); engine.setPageSegMode(4);
            engine.setVariable("user_defined_dpi", "300");
            engine.setVariable("thresholding_method", "2");
            checkCancelled();
            String text;
            if(locateTable) {
                var lines=engine.getWords(image,2);
                checkCancelled();
                java.awt.Rectangle header=null,footer=null;
                for(var line:lines) {
                    String value=java.text.Normalizer.normalize(line.getText(),java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}","").toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+"," ").strip();
                    if(header==null && ReceiptImportService.isProductHeader(value)) {
                        header=line.getBoundingBox();continue;
                    }
                    if(header!=null && line.getBoundingBox().y>header.y+header.height
                            && value.matches(".*(?:total\\s+a\\s+pagar|sub\\s*(?:tot|sot)|guaran|original\\s*[-:]|duplicado).*$")) {
                        footer=line.getBoundingBox();break;
                    }
                }
                if(header!=null && footer!=null && footer.y-header.y>50 && footer.y-header.y<image.getHeight()*0.65) {
                    int x=Math.max(0,header.x-24),y=Math.max(0,header.y-18);
                    int right=Math.min(image.getWidth(),header.x+header.width+28);
                    int bottom=Math.min(image.getHeight(),footer.y);
                    image=new ReceiptImageService().crop(image,new pos.model.ReceiptRegion(x/(double)image.getWidth(),y/(double)image.getHeight(),right/(double)image.getWidth(),bottom/(double)image.getHeight()));
                    engine.setPageSegMode(6);engine.setVariable("thresholding_method","0");
                    checkCancelled();
                    text=engine.doOCR(image);
                } else {text=lines.stream().map(net.sourceforge.tess4j.Word::getText).collect(java.util.stream.Collectors.joining("\n"));}
            } else {
                engine.setPageSegMode(6);engine.setVariable("thresholding_method","0");
                text=engine.doOCR(image);
            }
            checkCancelled();
            if (text == null) { text = ""; }
            var output = new ByteArrayOutputStream(); ImageIO.write(image, "png", output);
            return new ReceiptScan(text, new ReceiptImportService().candidates(text), output.toByteArray());
        } catch (ValidationException exception) { throw exception; }
        catch (LinkageError exception) {
            throw new ValidationException("No pudo iniciar el motor OCR local. Revisa el runtime de Microsoft Visual C++ x64 y las bibliotecas incluidas.");
        } catch (IOException | TesseractException exception) {
            throw new ValidationException("No se pudo leer la foto. Usa un JPG o PNG nitido, con el ticket completo.");
        } finally {
            if (directory != null) {
                try { Files.deleteIfExists(directory.resolve("spa.traineddata")); Files.deleteIfExists(directory); }
                catch (IOException ignored) { directory.toFile().deleteOnExit(); directory.resolve("spa.traineddata").toFile().deleteOnExit(); }
            }
        }
    }
}
