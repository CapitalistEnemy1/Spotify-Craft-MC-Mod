import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Bake the reusable luminance and specular layers once, outside the game. */
public class MenuTextures {
    static int clamp(double v) { return Math.clamp((int)Math.round(v),0,255); }

    static void write(Path out, String name, BufferedImage image) throws Exception {
        Path path=out.resolve(name+".png");
        ImageIO.write(image,"png",path.toFile());
        Files.writeString(out.resolve(name+".png.mcmeta"),"{\"texture\":{\"blur\":true,\"clamp\":true}}");
    }

    static void glass(Path in, Path out, String name) throws Exception {
        BufferedImage src=ImageIO.read(in.resolve(name+".png").toFile());
        int w=src.getWidth(),h=src.getHeight();
        var tone=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        var gloss=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int pixel=src.getRGB(x,y), alpha=pixel>>>24;
            int r=(pixel>>16)&255,g=(pixel>>8)&255,b=pixel&255;
            double l=.24*r+.64*g+.12*b;
            double chroma=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
            int gray=clamp(l*1.15+chroma*.25);
            int shine=clamp(Math.max(0,l-22-chroma*.65)*alpha/255.);
            tone.setRGB(x,y,alpha<<24 | gray*0x10101);
            gloss.setRGB(x,y,shine<<24 | 0xffffff);
        }
        write(out,name,tone);
        write(out,name+"_light",gloss);
    }

    static void wave(Path out,String name,double phase) throws Exception {
        // Two identical periods. The client can sample a continuous window across the seam.
        int period=2048,h=512;
        var img=new BufferedImage(period*2,h,BufferedImage.TYPE_INT_ARGB);
        for(int x=0;x<period;x++) {
            double t=x*2*Math.PI/period;
            double axis=h*(.5+.245*Math.sin(t+phase)+.068*Math.sin(2*t-phase));
            double twist=51*Math.cos(1.5*t+phase);
            for(int y=0;y<h;y++) {
                double d=y-axis;
                double light=.055*Math.exp(-d*d/3800);
                for(int i=-4;i<=4;i++) {
                    double v=d-twist*i/4;
                    if(Math.abs(v)>40) continue;
                    double weight=Math.abs(i)==4?.86:.23;
                    light+=weight*(Math.exp(-v*v/2.25)+.15*Math.exp(-v*v/58));
                }
                int pixel=clamp(255*light)<<24 | 0xffffff;
                img.setRGB(x,y,pixel);
                img.setRGB(x+period,y,pixel);
            }
        }
        write(out,name,img);
    }

    static int mix(int a,int b,double t) {
        t=Math.max(0,Math.min(1,t));
        int result=0;
        for(int shift=0;shift<=16;shift+=8)
            result |= clamp((a>>shift&255)*(1-t)+(b>>shift&255)*t)<<shift;
        return result;
    }

    static void space(Path out) throws Exception {
        int w=2048,h=1024;
        var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        var random=new java.util.Random(717);
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            double u=x/(double)w,v=y/(double)h;
            double cloud=v+.77*u-.99+.07*Math.sin(u*12+v*6)+.026*Math.sin(v*28+u*17);
            double haze=.65+.19*Math.sin(u*27-v*12)+.10*Math.cos(u*46+v*21)+.06*random.nextDouble();
            int nebula=mix(0x412068,0x254ca0,u+.21*Math.sin(v*14));
            int rgb=mix(0x06071a,nebula,haze*Math.exp(-cloud*cloud*10));
            rgb=mix(rgb,0xbc76ff,.24*haze*Math.exp(-cloud*cloud*210));
            rgb=mix(0x06071a,rgb,.16+Math.min(.84,u*1.7));
            image.setRGB(x,y,0xff000000|rgb);
        }
        var g=image.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        for(int i=0;i<2100;i++) {
            int x=random.nextInt(w),y=random.nextInt(h),r=i%55==0?3:1;
            g.setColor(new java.awt.Color(215,229,255,65+random.nextInt(185)));
            g.fillOval(x-r,y-r,2*r,2*r);
            if(r==3) {
                g.drawLine(x-7,y,x+7,y);
                g.drawLine(x,y-7,x,y+7);
            }
        }
        g.dispose();
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            double dx=Math.max(0,52-Math.min(x,w-1-x)),dy=Math.max(0,52-Math.min(y,h-1-y));
            if(dx>0 && dy>0) image.setRGB(x,y,(image.getRGB(x,y)&0xffffff)|clamp((52-Math.hypot(dx,dy))*255)<<24);
        }
        write(out,"cosmos",image);
        for(int k=0;k<2;k++) {
            int size=768;
            var planet=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<size;y++) for(int x=0;x<size;x++) {
                double r=k==0?198:320;
                double u=(x-384)/r,v=(y-384)/r;
                double a=u*.951-v*.309,b=u*.309+v*.951;
                double d=Math.hypot(u,v),ring=Math.hypot(a,b*4);
                int pixel=0;
                if(d<1) {
                    double z=Math.sqrt(1-d*d);
                    double stripe=b-.13*z+.02*Math.sin(10*a+4*b);
                    double band=.5+.25*Math.cos(22*stripe)+.19*Math.sin(45*stripe)+.06*Math.sin(124*stripe);
                    int c=k==0?mix(0x9861d5,0xffb28a,band):mix(0x1259ba,0x85f4ff,band);
                    double light=Math.max(0,-.68*u-.62*v+.30*z);
                    c=mix(0x110d39,c,.09+.91*Math.pow(light,.72));
                    c=mix(c,k==0?0xffdaae:0xaceaff,Math.pow(d,14)*(.25+.73*light));
                    pixel=0xff000000|c;
                } else if(d<1.19) {
                    pixel=clamp(120*Math.exp(-22*(d-1)))<<24|0x877bff;
                }
                if(k==0 && (d>=1 || b>0) && ring>1.17 && ring<1.82 && Math.abs(ring-1.52)>.035) {
                    int c=mix(0xa882f2,0xffdac2,.5+.5*Math.sin(ring*64));
                    pixel=clamp(185+55*Math.cos(111*ring))<<24|c;
                }
                planet.setRGB(x,y,pixel);
            }
            write(out,k==0?"saturn":"ice",planet);
        }
    }

    public static void main(String[] args) throws Exception {
        ImageIO.setUseCache(false);
        Path in=Path.of(args[0]),out=Files.createDirectories(Path.of(args[1]));
        for(String name:new String[]{"active","bar","deck","grove","obsidian","portrait","shell","oak0","oak1"})
            glass(in,out,name);
        space(out);
        wave(out,"crest",0);
        wave(out,"drift",1.7);
        var dot=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<48;y++) for(int x=0;x<48;x++) {
            double d=Math.hypot(x-23.5,y-23.5);
            dot.setRGB(x,y,clamp(255*(Math.clamp(6-d,0,1)+.45*Math.exp(-d*d/92)))<<24|0xffffff);
        }
        write(out,"spark",dot);
    }
}
