package dev.neonlyrics.hud;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.neonlyrics.NeonLyrics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class Wardrobe {
    private static final int[][] FACES = {{0,4,6,2},{1,3,7,5},{0,1,5,4},{2,6,7,3},{0,2,3,1},{4,5,7,6}};
    private static void box(VertexConsumer out, Matrix4f m, float x, float y, float z, float w, float h, float d, int color) {
        for (int i=0;i<6;i++) {
            int sign=(i&1)*2-1;
            for (int k:FACES[i]) {
                out.addVertex(m,x+(k&1)*w,y+((k>>1)&1)*h,z+((k>>2)&1)*d)
                    .setColor(color|0xff000000).setUv(.5F,.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880).setNormal(i/2==0?sign:0,i/2==1?sign:0,i/2==2?sign:0);
            }
        }
    }
    public static void draw(dev.neonlyrics.compat.MultiBufferSource buffers, VertexConsumer out, Matrix4f base, LocalPlayer player, Vec3 cam, float pt) {
        var c=NeonLyrics.cfg();
        Vec3 pos=player.getPosition(pt).subtract(cam);
        float t=(Studio.now()%60000L)*.001F, bob=(float)Math.sin(t*Math.PI);
        Matrix4f m=new Matrix4f(base).translate((float)pos.x,(float)pos.y+player.getEyeHeight()-.23F,(float)pos.z)
            .rotateY((float)Math.toRadians(180-player.yBodyRot));
        int a=Theme.accent(), dark=0x122324;
        if (c.backStyle==1) {
            Matrix4f cape=new Matrix4f(m).translate(0,0,.18F).rotateX(-.19F-.05F*bob);
            var texture=c.capeDesign>=3 ? dev.neonlyrics.gui.CapeLibrary.texture(c.capeDesign-3) : null;
            if(texture!=null) {
                var cloth=buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture));
                for(int face=0;face<2;face++) for(int j=0;j<4;j++) {
                    int k=face==0?j:3-j;
                    float u=(k==1 || k==2)?1:0,v=k<2?1:0;
                    cloth.addVertex(cape,.64F*(u-.5F),-v,.03F).setColor(0xffffffff)
                        .setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,0,face==0?1:-1);
                }
            } else if(c.capeDesign==1) {
                box(out,cape,-.32F,-1,0,.64F,1,.036F,0x151339);
                for(int i=-5;i<=5;i++) {
                    float width=(float)Math.sqrt(30-i*i)*.035F;
                    box(out,cape,-width,-.46F+i*.035F,.04F,2*width,.036F,.01F,i<0?0xfd7997:0xffce84);
                }
                box(out,cape,-.32F,-.48F,.055F,.64F,.04F,.01F,0x151339);
                box(out,cape,-.32F,-.56F,.055F,.64F,.03F,.01F,0x151339);
            } else if(c.capeDesign==2) {
                box(out,cape,-.32F,-1,0,.64F,1,.036F,0x821c42);
                for(int side:new int[]{-1,1}) box(out,cape,side*.28F-.02F,-1,.04F,.04F,1,.01F,0xf8c661);
                for(int i=-4;i<=4;i++) {
                    float width=.04F*(5-Math.abs(i));
                    box(out,cape,-width,-.55F+i*.055F,.04F,2*width,.056F,.01F,0xffd478);
                }
                box(out,cape,-.05F,-.59F,.052F,.1F,.13F,.01F,0xfff5d0);
            } else {
                box(out,cape,-.32F,-1,0,.64F,1,.036F,dark);
                box(out,cape,-.32F,-.97F,.037F,.64F,.06F,.01F,a);
                for (int i=-2;i<=2;i++) box(out,cape,i*.08F-.02F,-.49F,.04F,.04F,.34F-.09F*Math.abs(i),.01F,a);
            }
        } else if (c.backStyle==2) {
            for (int side : new int[]{-1,1}) {
                Matrix4f wing=new Matrix4f(m).translate(side*.15F,-.15F,.22F).rotateY(-side*(.48F+.29F*bob)).rotateZ(side*.38F);
                if(c.wingDesign==1) {
                    for(int i=0;i<12;i++) {
                        float x=side*i*.095F-.05F, top=.35F*(float)Math.sin(i*.25F);
                        float height=.64F-i*.035F+.09F*Math.abs(i%4-2);
                        box(out,wing,x,top-height,0,.10F,height,.045F,i%4==0?0x321730:0xbe3159);
                        box(out,wing,x,top,0,.10F,.085F,.065F,0x29182e);
                    }
                } else if(c.wingDesign==2) {
                    for(int i=0;i<6;i++) {
                        Matrix4f shard=new Matrix4f(wing).rotateZ(-side*(.42F+i*.36F));
                        float len=1.05F-i*.085F;
                        box(out,shard,-.055F,0,0,.11F,len,.08F,i%2==0?0x81dfff:0xbca2ff);
                        box(out,shard,-.027F,len,0,.054F,.08F,.055F,0xe8fcff);
                    }
                } else if(c.wingDesign==3) {
                    for(int i=0;i<10;i++) {
                        float x=side*i*.088F-.044F;
                        float top=.53F*(float)Math.sqrt(1-Math.pow((i-5)/5.2,2));
                        float lower=.44F*(float)Math.sin((i+1)*.285);
                        box(out,wing,x,-lower,0,.09F,top+lower,.042F,0x18162d);
                        if(i%4!=0 && i!=9) {
                            box(out,wing,x,.025F,.045F,.088F,top-.10F,.01F,0xff9871);
                            box(out,wing,x,-lower+.06F,.045F,.088F,lower-.09F,.01F,0xe760ab);
                        }
                    }
                } else for (int i=0;i<8;i++) {
                    float h=.75F-.073F*i, x=side*i*.11F-.058F;
                    box(out,wing,x,-h,0,.116F,h,.06F,i%2==0?a:0xc1ffee);
                    box(out,wing,x,0,0,.116F,.06F,.06F,dark);
                }
            }
        } else if (c.backStyle==3) {
            box(out,m,-.27F,-.62F,.17F,.54F,.6F,.23F,dark);
            box(out,m,-.22F,-.57F,.4F,.44F,.23F,.06F,a);
            box(out,m,-.24F,-.24F,.4F,.48F,.15F,.04F,0x428573);
            box(out,m,-.04F,-.29F,.44F,.08F,.12F,.03F,0xffcf74);
        }
        if (c.buddy>0) {
            m.translate(.68F,.24F+.07F*bob,.12F);
            box(out,m,-.15F,0,-.14F,.3F,.27F,.28F,c.buddy==1?a:0x393448);
            for (int side:new int[]{-1,1}) {
                box(out,m,side*.075F-.023F,.12F,-.15F,.046F,.055F,.31F,c.buddy==1?dark:a);
                if(c.buddy==2) box(out,m,side*.1F-.04F,.27F,0,.08F,.09F,.09F,0x393448);
                else box(out,m,.22F*side,-.07F*bob,0,.04F,.04F,.04F,0xe1fff5);
            }
        }
    }
}
