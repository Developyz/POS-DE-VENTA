package pos.service;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;
import pos.model.ReceiptRegion;

class ReceiptImageServiceTest {
    @Test void cropUsesDisplayedImageCoordinatesAndKeepsIndependentPixels() {
        var source = new BufferedImage(200,100,BufferedImage.TYPE_INT_RGB);
        source.setRGB(50,25,Color.RED.getRGB());
        var cropped = new ReceiptImageService().crop(source,new ReceiptRegion(.25,.25,.75,.75));
        assertEquals(100,cropped.getWidth()); assertEquals(50,cropped.getHeight());
        assertEquals(Color.RED.getRGB(),cropped.getRGB(0,0));
        cropped.setRGB(0,0,Color.WHITE.getRGB());assertEquals(Color.RED.getRGB(),source.getRGB(50,25));
        assertThrows(IllegalArgumentException.class,()->new ReceiptRegion(Double.NaN,0,1,1));
        assertThrows(IllegalArgumentException.class,()->new ReceiptRegion(.5,.5,.4,.6));
    }
    @Test void paperSuggestionRemovesColoredBackgroundWithoutChangingOriginal() {
        var source = new BufferedImage(400,800,BufferedImage.TYPE_INT_RGB);var graphics=source.createGraphics();
        try {graphics.setColor(Color.BLUE);graphics.fillRect(0,0,400,800);graphics.setColor(Color.WHITE);graphics.fillRect(100,100,200,600);}
        finally {graphics.dispose();}
        var crop=new ReceiptImageService().suggestPaperCrop(source);
        assertTrue(crop.getWidth()<250);assertTrue(crop.getHeight()<650);
        assertEquals(Color.WHITE.getRGB(),crop.getRGB(crop.getWidth()/2,crop.getHeight()/2));
        assertEquals(400,source.getWidth());
    }
    @Test void smallImageIsUpscaledWithWhiteOcrBorder() {
        var source=new BufferedImage(220,480,BufferedImage.TYPE_INT_RGB);var graphics=source.createGraphics();
        try {graphics.setColor(Color.WHITE);graphics.fillRect(0,0,220,480);graphics.setColor(Color.BLACK);graphics.drawString("PRODUCTO 1000",20,60);}
        finally {graphics.dispose();}
        var result=new ReceiptImageService().improve(source);
        assertTrue(result.getWidth()>800);assertTrue(result.getHeight()>1500);
        assertEquals(255,result.getRGB(0,0)&255);
    }
}
