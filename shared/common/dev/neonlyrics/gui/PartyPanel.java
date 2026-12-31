package dev.neonlyrics.gui;

import dev.neonlyrics.party.Room;
import dev.neonlyrics.compat.Compat;
import dev.neonlyrics.lyrics.*;
import dev.neonlyrics.util.Fx;
import dev.neonlyrics.hud.*;
import net.anonbot.radiomod.RadioModClient;
import java.util.*;
import java.util.concurrent.*;
import com.google.gson.JsonParser;
import java.net.URI;

public final class PartyPanel {
    private static volatile Room room;
    private static volatile boolean busy;
    private static volatile String status="Copy a friend's SC19 code first";
    private static volatile int generation;
    private static volatile boolean copyInvite;
    private static long lastTick;
    private static int lastCount=-1;
    private static final Map<String,int[]> faces=new LinkedHashMap<>();
    private PartyPanel(){}
    private static String face(String encoded) {
        try {
            var json=new String(Base64.getDecoder().decode(encoded),java.nio.charset.StandardCharsets.UTF_8);
            String url=JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures")
                .getAsJsonObject("SKIN").get("url").getAsString();
            if(!url.matches("https?://textures\\.minecraft\\.net/texture/[a-fA-F0-9]{32,64}"))return "";
            var conn=(java.net.HttpURLConnection)URI.create(url.replace("http:","https:")).toURL().openConnection();
            conn.setConnectTimeout(3000);conn.setReadTimeout(3000);conn.setInstanceFollowRedirects(false);
            try(var input=conn.getInputStream()){
                var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(input.readNBytes(131072)));
                if(image==null||image.getWidth()!=64||image.getHeight()<16)return "";
                var data=new StringBuilder();
                for(int y=8;y<16;y++)for(int x=8;x<16;x++){
                    int hat=image.getRGB(x+32,y), base=image.getRGB(x,y);
                    data.append(HexFormat.of().toHexDigits((hat>>>24)>127?hat:base).substring(2));
                }
                return data.toString();
            } finally {conn.disconnect();}
        }catch(Exception ignored){return "";}
    }
    private static synchronized void start(LyricsScreen ui,String invite,boolean follow){
        if(busy||room!=null)return;
        if(invite!=null&&!Room.valid(invite)){status="Copy a valid SC19 code first";return;}
        PartyFollow.reset(follow);
        String name=Fx.myName();
        String skin=ui.partySkin();
        int run=++generation;busy=true;status="Starting party...";
        CompletableFuture.runAsync(()->{
            try{
                Room next=Room.connect(new Room.Member(name,face(skin)),invite);
                synchronized(PartyPanel.class){
                    if(run!=generation){next.close();return;}
                    if(next.closed())status=next.reason();
                    else {status=invite==null?"Party started":"Joining party";copyInvite=invite==null;room=next;}
                }
            }catch(Exception e){if(run==generation)status="Unable to connect to relay";}
            finally{if(run==generation)busy=false;}
        });
    }
    private static synchronized void leave(){
        generation++;busy=false;copyInvite=false;
        Room old=room;room=null;
        if(old!=null)old.close();
        PartyFollow.reset(false);
        FreeFollow.clear();
        faces.clear();lastCount=-1;status=old==null?"Connection cancelled":old.hosting()?"You ended the party":"You left the party";
    }
    public static void tick(){
        Room active=room;
        if(active==null)return;
        if(active.closed()){leave();status=active.reason();return;}
        if(copyInvite && active.hosting()){
            copyInvite=false;
            try{Fx.clipboard(active.invite());status="Code copied - share privately";}
            catch(Exception ignored){status="Click to copy your code";}
        }
        long now=System.nanoTime();
        if(now-lastTick<200000000L && lastTick!=0)return;
        lastTick=now;
        if(active.hosting()){
            var track=SpotifyClient.now();
            var radio=RadioModClient.getInstance();
            String station=radio!=null&&radio.isRadioPlaying()?radio.getCurrentStationName():"";
            active.song(new Room.Song(track.title,track.artist,station,track.progressNow(0),track.playing,station.isBlank()?FreeFollow.hostId(track):""));
        }
        var state=active.view();
        if(!active.hosting() && state!=null){
            PartyFollow.update(state,false);
            active.report(state,PartyFollow.report());
        }
        if(state!=null && state.cue()!=0){
            long left=state.cue()-now;
            int count=(int)Math.ceil(left/1e9);
            if(count>=0 && count!=lastCount){
                lastCount=count;
                Island.notify(count==0?"Listen Together - GO!":"Listen Together - "+count,true);
            }
        }
    }
    static void draw(LyricsScreen ui){
        Room active=room;
        ui.gStart("Listen Together",null);
        if(active==null){
            if(busy)ui.linkRow("Cancel",status,PartyPanel::leave);
            else {
                ui.linkRow("Host party","Auto-match via ListenBrainz and copy code",()->{
                    FreeFollow.useLookup=true;start(ui,null,false);
                });
                ui.linkRow("Join & Follow",status,()->{
                    String raw=Fx.readClipboard();
                    start(ui,raw==null?"":raw.strip(),true);
                });
                ui.linkRow("Host manually","No lookup - attach each song link",()->{FreeFollow.useLookup=false;start(ui,null,false);});
                ui.linkRow("Watch only","Join without controlling my music",()->{
                    String raw=Fx.readClipboard();
                    start(ui,raw==null?"":raw.strip(),false);
                });
            }
            ui.gEnd();
            ui.note("Free sync: use Automatic mode with Spotify desktop running. Join & Follow can open tracks, pause, resume and seek. Your app may require pressing Play. Host party sends title, artist and album to ListenBrainz. Use Host manually to opt out.");
            ui.note("Beta: Host or Join uses the public EMQX test relay. It sees your IP. Names, skin faces, sync status and host song details are encrypted. Keep codes private. Each player uses their own audio.");
            return;
        }
        var state=active.view();
        if(state==null){ui.linkRow("Joining party...","Click to cancel",PartyPanel::leave);ui.gEnd();return;}
        if(active.hosting()){
            ui.linkRow("Copy party code",status,()->{Fx.clipboard(active.invite());status="Code copied - share privately";});
            if(state.song().station().isBlank()&&!state.song().title().isBlank()&&state.song().trackId().isEmpty()){
                ui.linkRow(FreeFollow.useLookup?"Retry song match":"Enable auto-match",
                    FreeFollow.useLookup?"No track ID yet - guests may need a link":"Send song details to ListenBrainz",FreeFollow::retryLookup);
            }
            ui.linkRow("Attach Spotify song link",!state.song().trackId().isEmpty()?"Song ID ready - click to override":FreeFollow.hint().isBlank()?"Copy link in Spotify, then click here":FreeFollow.hint(),()->status=FreeFollow.attach(Fx.readClipboard()));
            ui.linkRow("Start countdown","10 seconds to press play",active::countdown);
        }
        ui.linkRow(active.hosting()?"End party":"Leave party",state.members().size()+" / 8 listeners",PartyPanel::leave);
        ui.gEnd();
        var song=state.song();
        ui.gStart("Host playback",null);
        if(!active.hosting()){
            ui.linkRow("Sync now",PartyFollow.status(),()->PartyFollow.update(active.view(),true));
            if(PartyFollow.enabled())ui.linkRow("Stop following","Stay in the party",()->PartyFollow.reset(false));
            ui.linkRow("Open party music folder","Add Artist - Title.wav",PartyFollow::folder);
        }
        if(!song.station().isBlank())ui.linkRow("Find station in Radio",song.station(),()->ui.partyRadio(song.station()));
        if(!song.title().isBlank()){
            long sec=state.playhead(System.nanoTime())/1000;
            ui.linkRow(song.title(),(song.playing()?"Playing  ":"Paused  ")+sec/60+":"+(sec%60<10?"0":"")+sec%60+"  "+song.artist(),
                ()->{
                    if(active.hosting())Fx.clipboard(song.title()+" - "+song.artist());
                    else PartyFollow.update(active.view(),true);
                });
            ui.linkRow("Find on Spotify","Open search in your browser",()->Compat.openUri(Library.searchLink(song.title(),song.artist())));
        } else if(song.station().isBlank())ui.note("Waiting for the host to play music");
        ui.gEnd();
        ui.gStart("Listeners",null);
        for(int i=0;i<state.members().size();i++)ui.partyMember(state.members().get(i),i);
        ui.gEnd();
    }
    static String label(Room.Member m){
        Room active=room;return active==null?"":active.label(m);
    }
    public static java.util.List<Room.Member> roster(){
        var active=room;
        if(active==null||active.closed())return java.util.List.of();
        var state=active.view();
        return state==null?java.util.List.of():state.members();
    }
    public static int[] pixels(Room.Member member){
        if(faces.size()>32)faces.clear();
        return faces.computeIfAbsent(member.face(),key->{
            int[] data=new int[64];
            if(key.isEmpty()){
                for(int y=0;y<8;y++)for(int x=0;x<8;x++)
                    data[y*8+x]=y<2||y==2&&(x==0||x==7)?0x422916:y==4&&(x==1||x==2||x==5||x==6)?0x24354d:y==6&&x>=2&&x<=5?0x743829:0xb88665;
            } else for(int i=0;i<64;i++)data[i]=Integer.parseInt(key,i*6,i*6+6,16);
            return data;
        });
    }
}
