package pos.service;

import java.awt.*;
import java.awt.image.BufferedImage;
import com.recognition.software.jdeskew.ImageDeskew;
import net.sourceforge.tess4j.util.ImageHelper;
import pos.model.ReceiptRegion;

public class ReceiptImageService {
    public BufferedImage crop(BufferedImage source, ReceiptRegion region) {
        int x = (int) Math.floor(region.left() * source.getWidth());
        int y = (int) Math.floor(region.top() * source.getHeight());
        int right = Math.min(source.getWidth(), (int) Math.ceil(region.right() * source.getWidth()));
        int bottom = Math.min(source.getHeight(), (int) Math.ceil(region.bottom() * source.getHeight()));
        return copy(source.getSubimage(x, y, right - x, bottom - y));
    }
    private BufferedImage copy(BufferedImage source) {
        var target = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = target.createGraphics();
        try { graphics.setColor(Color.WHITE); graphics.fillRect(0,0,target.getWidth(),target.getHeight()); graphics.drawImage(source,0,0,null); }
        finally { graphics.dispose(); }
        return target;
    }
    public BufferedImage suggestPaperCrop(BufferedImage source) {
        double scale = Math.min(1, 600.0 / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) (source.getWidth()*scale)), height = Math.max(1, (int) (source.getHeight()*scale));
        var small = ImageHelper.getScaledInstance(source,width,height);
        byte[] mask = new byte[width*height];
        for (int y=0;y<height;y++) for(int x=0;x<width;x++) {
            int rgb=small.getRGB(x,y), r=(rgb>>16)&255, g=(rgb>>8)&255, b=rgb&255;
            int difference=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
            if ((r+g+b)/3 >= 125 && difference < 45) { mask[y*width+x]=1; }
        }
        int[] queue = new int[mask.length]; int bestArea=0, bestX=0,bestY=0,bestRight=width,bestBottom=height;
        for (int seed=0;seed<mask.length;seed++) {
            if(mask[seed]!=1) {continue;}
            int head=0,tail=0;queue[tail++]=seed;mask[seed]=2;
            int minX=width,minY=height,maxX=0,maxY=0;
            while(head<tail) {
                int cell=queue[head++],x=cell%width,y=cell/width;
                minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);
                if(x>0 && mask[cell-1]==1) {mask[cell-1]=2;queue[tail++]=cell-1;}
                if(x+1<width && mask[cell+1]==1) {mask[cell+1]=2;queue[tail++]=cell+1;}
                if(y>0 && mask[cell-width]==1) {mask[cell-width]=2;queue[tail++]=cell-width;}
                if(y+1<height && mask[cell+width]==1) {mask[cell+width]=2;queue[tail++]=cell+width;}
            }
            double ratio=(maxY-minY+1.0)/(maxX-minX+1.0);
            if(tail>bestArea && tail>mask.length*0.07 && ratio>1.2 && ratio<9
                    && maxX-minX<width*0.95 && maxY-minY>height*0.3) {
                bestArea=tail;bestX=minX;bestY=minY;bestRight=maxX+1;bestBottom=maxY+1;
            }
        }
        if(bestArea==0) {return source;}
        double pad=0.012;
        return crop(source,new ReceiptRegion(Math.max(0,bestX/(double)width-pad),Math.max(0,bestY/(double)height-pad),
                Math.min(1,bestRight/(double)width+pad),Math.min(1,bestBottom/(double)height+pad)));
    }
    public BufferedImage improve(BufferedImage source) {
        double scale = source.getWidth()<1000 ? Math.min(4,1200.0/source.getWidth()) : 1;
        scale = Math.min(scale, Math.sqrt(20_000_000.0/(source.getWidth()*(double)source.getHeight())));
        var image = ImageHelper.convertImageToGrayscale(ImageHelper.getScaledInstance(source,
                Math.max(1,(int)(source.getWidth()*scale)),Math.max(1,(int)(source.getHeight()*scale))));
        // Small-angle correction only. Perspective and curved paper still require a better capture.
        var sample = image.getWidth()>1000 ? ImageHelper.getScaledInstance(image,1000,Math.max(1,image.getHeight()*1000/image.getWidth())) : image;
        double skew = new ImageDeskew(sample).getSkewAngle();
        if (Double.isFinite(skew) && Math.abs(skew)>=0.2 && Math.abs(skew)<=7) { image=ImageHelper.rotateImage(image,-skew); }
        var bordered = new BufferedImage(image.getWidth()+32,image.getHeight()+32,BufferedImage.TYPE_BYTE_GRAY);
        var graphics=bordered.createGraphics();
        try {graphics.setColor(Color.WHITE);graphics.fillRect(0,0,bordered.getWidth(),bordered.getHeight());graphics.drawImage(image,16,16,null);}
        finally {graphics.dispose();}
        return bordered;
    }
}
