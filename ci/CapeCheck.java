package dev.neonlyrics.gui;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.nio.file.*;

public class CapeCheck {
    public static void main(String[] args) throws Exception {
        Path p=Files.createTempFile("spotifycraft-test", ".png");
        try {
            for(int width:new int[]{64,128,20}) {
                var image=new BufferedImage(width,width==20?32:width/2,2);
                int corner=width==20?0:width/64;
                image.setRGB(corner,corner,0xffed1048);
                ImageIO.write(image,"png",p.toFile());
                var out=ImageIO.read(new ByteArrayInputStream(CapeImage.read(p)));
                if(out.getWidth()!=320 || out.getHeight()!=512 || out.getRGB(0,0)!=0xffed1048) throw new AssertionError();
            }
            Files.writeString(p,"invalid image");
            reject(p);
            ImageIO.write(new BufferedImage(2049,1,2),"png",p.toFile());
            reject(p);
            System.out.println("Cape image checks passed");
        } finally { Files.deleteIfExists(p); }
    }
    static void reject(Path p) throws Exception {
        try { CapeImage.read(p); throw new AssertionError(); } catch(IOException expected) {}
    }
}
