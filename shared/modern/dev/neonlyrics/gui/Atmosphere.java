package dev.neonlyrics.gui;

import dev.neonlyrics.hud.Finish;
import dev.neonlyrics.hud.Gfx;
import dev.neonlyrics.hud.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;

final class Atmosphere {
    private record Glass(Identifier base, Identifier highlight) {}
    private static final Map<Identifier,Glass> GLASS=new HashMap<>();
    private static final Identifier CREST=texture("crest"), DRIFT=texture("drift"), SPARK=texture("spark");

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("neonlyrics","textures/gui/finish/"+name+".png");
    }

    static void glass(GuiGraphicsExtractor g, Identifier id, int x,int y,int w,int h) {
        Glass layers=GLASS.computeIfAbsent(id, key -> {
            String path=key.getPath();
            String name=path.substring(path.lastIndexOf('/')+1,path.length()-4);
            return new Glass(texture(name),texture(name+"_light"));
        });
        int color=Finish.tint();
        if (id==Dashboard.SHELL || id==Dashboard.TILE || id==Dashboard.PLAYER || id==Dashboard.SEARCH)
            color=Gfx.lerpColor(color,0xffffff,.18F);
        Dashboard.blit(g,layers.base(),x,y,0F,0F,w,h,w,h,Gfx.argb(color,1F));
        Dashboard.blit(g,layers.highlight(),x,y,0F,0F,w,h,w,h,Gfx.argb(0xffffff,.86F));
    }

    static void waves(GuiGraphicsExtractor g,int x,int y,int width,int height,double phase,float alpha) {
        // Float UVs move two independently twisted ribbons without an animation atlas.
        float u=(float)(phase*2048);
        Dashboard.blit(g,CREST,x,y,u,0F,width,height,2048,512,4096,512,Gfx.argb(Theme.accent(),alpha));
        Dashboard.blit(g,DRIFT,x,y,2048F-u,0F,width,height,2048,512,4096,512,Gfx.argb(Finish.secondary(),alpha*.84F));
    }

    private static final Identifier SPACE=texture("cosmos"), SATURN=texture("saturn"), ICE=texture("ice");

    static void space(GuiGraphicsExtractor g,int x,int y,int w,int h,double phase,boolean banner) {
        Dashboard.blit(g,SPACE,x,y,0F,0F,w,h,w,h,Gfx.argb(0xffffff,banner?1F:.88F));
        double t=phase*Math.PI*2;
        for(int i=0;i<(banner?24:48);i++) {
            float px=x+w*(.045F+.91F*((i*97+31)%163)/163F);
            float py=y+h*(.08F+.84F*((i*103+17)%151)/151F);
            float alpha=(float)(.58+.37*Math.sin(3*t+i*2.4));
            sprite(g,SPARK,px,py,(banner?6:7)+i%5,0,alpha);
        }
        float cx=x+w*(banner?.765F:.71F),cy=y+h*(banner?.50F:.53F);
        float size=Math.min(w*.4F,h*(banner?1.08F:.75F));
        float alpha=banner?1F:.48F;
        float moonX=cx+size*.53F*(float)Math.cos(t);
        float moonY=cy+size*.15F*(float)Math.sin(t)-size*.10F*(float)Math.cos(t);
        boolean behind=Math.sin(t)<0;
        if(behind) sprite(g,ICE,moonX,moonY,size*.12F,0,alpha);
        sprite(g,SATURN,cx,cy+size*.045F*(float)Math.sin(t),size,(float)(.14*Math.sin(t)),alpha);
        if(!behind) sprite(g,ICE,moonX,moonY,size*.12F,0,alpha);
        sprite(g,ICE,x+w*(banner?.53F:.15F),y+h*(float)(.26+.055*Math.cos(t)),size*.26F,(float)t,alpha);
    }

    static void sprite(GuiGraphicsExtractor g, Identifier texture,float x,float y,float size,float angle,float alpha) {
        g.pose().pushMatrix();
        g.pose().translate(x,y);
        g.pose().rotate(angle);
        g.pose().scale(size/256F,size/256F);
        Dashboard.blit(g,texture,-128,-128,0F,0F,256,256,256,256,Gfx.argb(0xffffff,alpha));
        g.pose().popMatrix();
    }

    static void snow(GuiGraphicsExtractor g,int x,int y,int w,int h,double phase,int count) {
        if(!Finish.christmas()) return;
        for(int i=0;i<count;i++) {
            double p=(i*.61803398875+phase*(1+i%3))%1;
            double u=(i*.41421356+.07)%1;
            float px=x+w*(float)(.035+.93*u+.014*Math.sin(6.283*p+2*i));
            float py=y+h*(float)(.05+.90*p);
            int size=Math.max(3,w*(4+i%5)/360);
            float fade=(float)Math.min(1,Math.min(p,1-p)*9);
            g.pose().pushMatrix();
            g.pose().translate(px,py);
            Dashboard.blit(g,SPARK,-size/2,-size/2,0F,0F,size,size,size,size,Gfx.argb(0xfff9ef,fade*.85F));
            g.pose().popMatrix();
        }
    }

    static void lights(GuiGraphicsExtractor g,double phase) {
        if(!Finish.christmas()) return;
        for(int i=0;i<=24;i++) {
            int x=55+62*i, y=24+(int)(39*Math.abs(Math.sin(Math.PI*i/8)));
            int color=switch(i%3) { case 0 -> 0xff5369; case 1 -> 0xffdb88; default -> 0xfff7e9; };
            float glow=.82F+.18F*(float)Math.cos(phase*12.56637+i);
            Dashboard.blit(g,SPARK,x-24,y-24,0F,0F,48,48,48,48,Gfx.argb(color,glow));
        }
    }
}
