package dev.neonlyrics.gui;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.hud.Finish;
import com.google.gson.Gson;

public class ThemeCheck {
    public static void main(String[] args) throws Exception {
        Gson gson=new Gson();
        for (int mask=0; mask<4; mask++) {
            String settings="{\"palette\":2,\"classicMenu\":true,\"spaceBackground\":"+((mask&1)!=0)+",\"spaceBanner\":"+((mask&2)!=0)+"}";
            var backup=SettingsIO.decode("{\"format\":\"SpotifyCraft/1\",\"settings\":"+settings+"}");
            int expected=mask==0?2:4;
            if (!backup.get(Config.class.getField("palette")).equals(expected)) throw new AssertionError();
            Config c=gson.fromJson(settings,Config.class);
            c.clamp();
            if (c.palette!=expected || !c.classicMenu) throw new AssertionError();
            if (gson.toJson(c).contains("spaceBackground") || SettingsIO.encode(c).contains("spaceBanner")) throw new AssertionError();
            c.palette=1;
            c.clamp();
            if (c.palette!=1) throw new AssertionError();
            Config copy=new Config();
            SettingsIO.apply(copy,SettingsIO.decode(SettingsIO.encode(c)));
            if (copy.palette!=1 || !copy.classicMenu) throw new AssertionError();
        }
        if (!Finish.name(4).equals("Starlight") || !Finish.name(5).equals("Classic")) throw new AssertionError();
        System.out.println("Theme migration and round-trip checks passed.");
    }
}
