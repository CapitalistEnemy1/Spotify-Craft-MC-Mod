package dev.neonlyrics.hud;

import dev.neonlyrics.NeonLyrics;

/** Shared menu colours. Media and user-selected lyric/sky colours bypass these roles. */
public final class Finish {
    private static final String[] NAMES = {"Classic","Gold","Neon","Christmas","Starlight"};

    public static String name(int index) { return NAMES[Math.floorMod(index,NAMES.length)]; }

    public static void step(int delta) {
        var c = NeonLyrics.cfg();
        c.palette = Math.floorMod(c.palette+delta,NAMES.length);
        c.rgbAccent = false;
    }

    public static final int STARLIGHT = 4;

    public static boolean starlight() { return NeonLyrics.cfg().palette == STARLIGHT; }

    public static boolean christmas() { return NeonLyrics.cfg().palette == 3; }

    public static int tint() {
        return switch (NeonLyrics.cfg().palette) {
            case 1 -> 0xffbc5e;
            case 2 -> 0x9877ff;
            case 3 -> 0xff4a66;
            case STARLIGHT -> 0x728dff;
            default -> Theme.accent();
        };
    }

    public static int secondary() {
        return switch (NeonLyrics.cfg().palette) {
            case 1 -> 0xff9756;
            case 2 -> 0xb495ff;
            case 3 -> 0xff7896;
            case STARLIGHT -> 0xeb9aff;
            default -> Gfx.lerpColor(Theme.accent(),0xffffff,.55F);
        };
    }

    public static int surface(int original) {
        var c = NeonLyrics.cfg();
        if (c.palette == 0 && c.accent == 0 && !c.rgbAccent) return original;
        int tint=tint();
        return switch(original) {
            case 3528347,6022299,6085030,5229464,3055224,2794895,2068326 -> Theme.accent();
            case 14939884,15269875,14545896,13822941,14086883 -> christmas()?0xfff4df:Gfx.lerpColor(tint,0xffffff,.9F);
            case 11983047,13035221,11062715,12448472,13493975 -> Gfx.lerpColor(tint,0xffffff,.76F);
            case 8826011,11387834,9283482,7905424 -> Gfx.lerpColor(tint,0xdddde5,.76F);
            case 4877919,5732714,4089174,4165488 -> Gfx.lerpColor(tint,0x717381,.70F);
            case 2771517,2839108,3232580,3036742 -> Gfx.lerpColor(0x17141c,tint,.34F);
            case 2376247,2046510,2046512,1784365 -> Gfx.lerpColor(0x14121a,tint,.25F);
            case 1716263,1518371,1980974,1321505 -> Gfx.lerpColor(0x100f16,tint,.20F);
            case 1188123,1253404,1319965,1056023,1056794,1057820 -> Gfx.lerpColor(0x0d0c12,tint,.115F);
            default -> Gfx.lerpColor(0x06060b,tint,.054F);
        };
    }
}
