package dev.neonlyrics.gui;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

final class CapeImage {
    static byte[] read(Path file) throws IOException {
        if(!Files.isRegularFile(file) || Files.size(file)>8388608) throw new IOException("Invalid size");
        try(var raw=Files.newInputStream(file); var stream=new MemoryCacheImageInputStream(raw)) {
            var reader=ImageIO.getImageReadersByFormatName("png").next();
            try {
                reader.setInput(stream);
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<1 || h<1 || w>2048 || h>2048) throw new IOException("Invalid dimensions");
                BufferedImage src=reader.read(0);
                // Standard 64 x 32 cape sheets store the back panel at (1,1).
                if(w==2*h && w%64==0) {
                    int unit=w/64;
                    src=src.getSubimage(unit,unit,10*unit,16*unit);
                }
                BufferedImage dst=new BufferedImage(320,512,BufferedImage.TYPE_INT_ARGB);
                var g=dst.createGraphics();
                try { g.drawImage(src,0,0,320,512,null); } finally { g.dispose(); }
                var out=new ByteArrayOutputStream();
                ImageIO.write(dst,"png",out);
                return out.toByteArray();
            } finally { reader.dispose(); }
        }
    }
}
