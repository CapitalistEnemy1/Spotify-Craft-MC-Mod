package dev.neonlyrics.lyrics;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.hud.Island;
import net.anonbot.radiomod.RadioModClient;

public final class Listening {
    private Listening() {}
    public static final SleepTimer timer=new SleepTimer();
    public static void tick(){
        dev.neonlyrics.gui.PartyPanel.tick();
        if(!timer.running() || !timer.expired(System.nanoTime())) return;
        var radio=RadioModClient.getInstance();
        if(radio!=null && radio.isRadioPlaying()){
            radio.stopRadio();
            Island.notify("Sleep timer - radio stopped",true);
            return;
        }
        var now=SpotifyClient.now();
        if(NeonLyrics.cfg().demoLyrics || now==null || !now.playing){
            Island.notify("Sleep timer finished",true);
            return;
        }
        if(SpotifyClient.autoMode()) LocalMedia.command("pause");
        else Library.pauseOnly();
        Island.notify("Sleep timer - pause requested",true);
    }
}
