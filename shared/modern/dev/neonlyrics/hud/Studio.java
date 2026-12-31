package dev.neonlyrics.hud;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import dev.neonlyrics.util.FpsBoost;
import dev.neonlyrics.util.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Studio {
    private static final String[] EMOTES = {"Wave", "Cheer", "Dance", "Bow"};
    private static final String[] BANNERS = {"Kill", "Double Kill", "Triple Kill", "Quad Kill", "Rampage", "GODLIKE"};
    private static Object player;
    private static long idle, lastKill, lastPreview, banner, card, wheel, gesture, cut;
    private static int streak, demo, shown, selection;
    private static double x, y, z;
    private static float yaw, pitch;
    private static String song = "";
    private static boolean afk;

    public static long now() { return System.nanoTime()/1000000L; }

    public static boolean combat() {
        Config c = NeonLyrics.cfg();
        return c.killBanner || c.killCam || c.rampage || c.killSound != 0;
    }

    public static void kill() {
        long t = now();
        streak = t-lastKill < 10000 ? Math.min(99,streak+1) : 1;
        lastKill = t;
        show(streak);
    }

    public static void preview() {
        long t = now();
        demo = t-lastPreview < 10000 ? demo%6+1 : 1;
        lastPreview = t;
        show(demo);
        Island.notify(BANNERS[demo-1],true);
    }

    private static void show(int count) {
        Config c = NeonLyrics.cfg();
        shown = count;
        banner = now();
        if (c.killCam) cut = banner+1200;
        if (c.killSound > 0 && c.sounds) Fx.combo(c.killSound,count);
    }

    public static int camera() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player != player || mc.getCameraEntity() != player ||
            mc.player.isSleeping() || mc.player.isDeadOrDying() || Island.screenOpen(mc)) return 0;
        Config c = NeonLyrics.cfg();
        if (c.killCam && now() < cut) return 3;
        return afk && c.afkCinema ? 2 : c.cameraMode;
    }

    public static void tick(Minecraft mc) {
        Config c = NeonLyrics.cfg();
        long t = now();
        var p = mc.player;
        if (p != player) {
            player = p;
            idle = t;
            lastKill = card = banner = wheel = gesture = cut = 0;
            shown = streak = 0;
            song = "";
            afk = false;
            if (p != null && c.alwaysBoost) FpsBoost.apply(true);
        }
        if (p == null) return;
        if (Island.screenOpen(mc) || x != p.getX() || y != p.getY() || z != p.getZ() ||
            yaw != p.getYRot() || pitch != p.getXRot() || p.isUsingItem()) idle = t;
        x=p.getX(); y=p.getY(); z=p.getZ(); yaw=p.getYRot(); pitch=p.getXRot();
        afk = t-idle >= 60000;
        if (p.isDeadOrDying()) { lastKill=0; streak=0; cut=0; }
        NowPlaying np = SpotifyClient.now();
        if (np.playing && np.hasTrack() && !song.equals(np.trackId)) {
            song = np.trackId;
            card = c.titleCards ? t : 0;
        }
        boolean pressed = false;
        while (NeonLyrics.keyEmote.consumeClick()) pressed = true;
        if (Island.screenOpen(mc)) { wheel = 0; return; }
        if (pressed && wheel == 0) { wheel = t; gesture=0; }
        if (wheel != 0) {
            selection = (int)((t-wheel)/550 % 4);
            if (!NeonLyrics.keyEmote.isDown()) {
                gesture=t;
                wheel=0;
                Island.notify(EMOTES[selection],true);
            }
        }
    }

    public static int emote() { return gesture != 0 && now()-gesture < 2400 ? selection : -1; }
    public static float phase() { return (now()-gesture)*0.001F; }

    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || Island.hidden(mc) || Island.screenOpen(mc)) return;
        Config c = NeonLyrics.cfg();
        int w=g.guiWidth(), h=g.guiHeight(), cx=w/2, cy=h/2, a=Theme.accent();
        long t=now();
        if (wheel != 0) {
            for (int i=0;i<4;i++) {
                int u=cx+new int[]{0,55,0,-55}[i], v=cy+new int[]{-37,0,37,0}[i];
                Gfx.round(g,u-24,v-10,48,20,9,i==selection?a:0x091b17,0.95F);
                Gfx.center(g,EMOTES[i],u,v-4,i==selection?0x061611:0xffffff,1,false);
            }
            Gfx.center(g,"Release",cx,cy-4,0xffffff,1,true);
            return;
        }
        if (shown>0 && t-banner < 2000 && (c.killBanner || c.rampage && shown==5)) {
            float alpha = Math.min(1F,(2000-(t-banner))/500F);
            if (shown==5 && c.rampage) {
                for (int i=0;i<16;i++) {
                    double angle=i*Math.PI/8;
                    float dx=(float)Math.cos(angle)*w, dy=(float)Math.sin(angle)*h;
                    float kink=(i%2==0?1:-1)*0.035F;
                    Gfx.aaStroke(g,new float[]{cx+dx*.11F,cx+dx*.25F+dy*kink,cx+dx*.33F,cx+dx*.65F},
                        new float[]{cy+dy*.11F,cy+dy*.25F-dx*kink,cy+dy*.33F,cy+dy*.65F},1,0xbaffef,alpha*.68F);
                }
            }
            Gfx.round(g,cx-63,cy-48,126,22,9,0x06110f,.88F*alpha);
            Gfx.center(g,BANNERS[Math.min(5,shown-1)]+"   x"+shown,cx,cy-41,a,alpha,false);
        }
        if (card != 0 && c.titleCards && t-card < 3600) {
            NowPlaying np = SpotifyClient.now();
            if (!np.hasTrack() || !song.equals(np.trackId)) return;
            float alpha = Math.min(1F,Math.min((t-card)/350F,(3600-t+card)/750F));
            int top=h*2/3-20+Math.round(6*(1-alpha)), width=Math.min(270,w-24);
            Gfx.round(g,cx-width/2,top,width,40,5,0x030808,.84F*alpha);
            Gfx.rect(g,cx-32,top,64,1,a,alpha);
            Gfx.center(g,Gfx.ellipsize(np.title,width-18),cx,top+9,0xffffff,alpha,false);
            Gfx.center(g,Gfx.ellipsize(np.artist,width-18),cx,top+23,a,alpha,false);
        }
    }
}
