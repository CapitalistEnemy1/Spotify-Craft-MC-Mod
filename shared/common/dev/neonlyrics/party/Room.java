package dev.neonlyrics.party;

import java.io.*;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

/** One encrypted beta room per client. No remote command, URL or audio fields. */
public final class Room implements AutoCloseable {
    public record Member(String name,String face) {
        public Member {
            if(!name.matches("[A-Za-z0-9_]{1,16}") || !(face.isEmpty() || face.matches("[0-9a-f]{384}")))
                throw new IllegalArgumentException("Invalid profile");
        }
    }
    public record Song(String title,String artist,String station,long position,boolean playing,String trackId) {
        public Song(String title,String artist,String station,long position,boolean playing) {
            this(title,artist,station,position,playing,"");
        }
        public Song {
            trackId=trackId!=null&&trackId.matches("[A-Za-z0-9]{22}")?trackId:"";
            title=clean(title); artist=clean(artist); station=clean(station);
            position=Math.clamp(position,0L,86400000L);
        }
        static String clean(String s){
            if(s==null)return "";
            s=s.substring(0,Math.min(96,s.length()));
            return s.replaceAll("[\\p{C}§]","").strip();
        }
    }
    public record View(List<Member> members,Song song,long cue,long received,long revision) {
        public View(List<Member> members,Song song,long cue,long received){this(members,song,cue,received,0);}
        public View(List<Member> members,Song song,long cue){this(members,song,cue,System.nanoTime());}
        public long playhead(long now){
            return song.position+(song.playing?Math.max(0,Math.min(16000,(now-received)/1000000L)):0);
        }
    }
    private static final Song EMPTY=new Song("","","",0,false);
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final Base64.Encoder B64=Base64.getUrlEncoder().withoutPadding();
    private static final ScheduledExecutorService workers=Executors.newScheduledThreadPool(3,r->{
        Thread t=new Thread(r,"SpotifyCraft-Party");t.setDaemon(true);return t;
    });
    private static byte[] random(int n){byte[] b=new byte[n];RANDOM.nextBytes(b);return b;}
    private final boolean host;
    private final Member self;
    private final byte[] key;
    private final long id;
    private final PartyRelay relay;
    private final Map<Long,Guest> guests=new LinkedHashMap<>();
    private final Map<Long,Long> seen=new HashMap<>();
    public enum Sync {
        CONNECTED("Connected"), WATCH("Watching"), LOCAL("Local WAV"), WAIT("Need link"), SWITCH("Switching"), MATCH("In sync"), HELP("Check app"), PAUSED("Paused");
        public final String label;
        Sync(String text){label=text;}
    }
    private long revision=1;
    private Sync report=Sync.CONNECTED;
    private long reportedRevision,reportedAt;
    public synchronized void report(View sample,Sync status){
        if(host||sample==null||state==null||sample.revision!=state.revision)return;
        reportedRevision=sample.revision;
        reportedAt=sample.received;
        report=status;
    }
    private Sync feedback(){
        if(report==Sync.WATCH)return report;
        if(state==null||reportedRevision!=state.revision||System.nanoTime()-reportedAt>3500000000L)
            return Sync.SWITCH;
        return report;
    }
    public synchronized String label(Member m){
        if(self.equals(m))return host?"Host":feedback().label;
        for(var g:guests.values())if(g.member.equals(m)){
            if(System.nanoTime()-g.at>3500000000L)return "Checking";
            if(g.sync==Sync.WATCH)return g.sync.label;
            if(g.revision==0)return "Update mod";
            return g.revision==revision?g.sync.label:Sync.SWITCH.label;
        }
        return "";
    }
    private record Guest(Member member,long at,Sync sync,long revision){}
    private volatile View state;
    private volatile boolean closed;
    private volatile String reason="Waiting for host";
    private volatile Song song=EMPTY;
    private volatile long cue;
    private volatile long lastHost;
    private ScheduledFuture<?> timer;
    private long serial;
    private final Object sending=new Object();

    static byte[] decode(String code){
        if(code==null || !code.matches("SC19-[a-zA-Z0-9_-]{22}"))throw new IllegalArgumentException();
        var key=Base64.getUrlDecoder().decode(code.substring(5));
        if(!("SC19-"+B64.encodeToString(key)).equals(code))throw new IllegalArgumentException();
        return key;
    }
    public static boolean valid(String code){
        try{decode(code);return true;}catch(IllegalArgumentException e){return false;}
    }
    public static Room connect(Member me,String code)throws Exception{
        Room result=new Room(me,code);
        try{
            result.lastHost=System.nanoTime();
            result.send(false);
            result.timer=workers.scheduleWithFixedDelay(result::pulse,1,1,TimeUnit.SECONDS);
            Thread reader=new Thread(result::listen,"SpotifyCraft-PartyReader");
            reader.setDaemon(true);reader.start();
            return result;
        }catch(Exception e){result.close();throw e;}
    }
    private Room(Member me,String code)throws Exception{
        host=code==null;
        self=me;
        key=host?random(16):decode(code);
        id=host?0:(RANDOM.nextLong()|1);
        String channel=B64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(key));
        relay=new PartyRelay(channel);
    }
    public boolean hosting(){return host;}
    public boolean closed(){return closed;}
    public String reason(){return reason;}
    public String invite(){return "SC19-"+B64.encodeToString(key);}
    private volatile long sampled;
    public synchronized void song(Song value){
        long now=System.nanoTime();
        long predicted=song.position+(song.playing?Math.max(0L,(now-sampled)/1000000L):0L);
        if(!song.title.equals(value.title)||!song.artist.equals(value.artist)
            ||!song.trackId.equals(value.trackId)||!song.station.equals(value.station)
            ||song.playing!=value.playing||Math.abs(predicted-value.position)>1500){
            // An acknowledgement for any earlier track or seek must expire immediately.
            revision++;
        }
        song=value;sampled=now;
    }
    public void countdown(){if(host&&!closed){cue=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);workers.execute(this::pulse);}}
    public synchronized View view(){
        if(!host)return state;
        long now=System.nanoTime();
        guests.values().removeIf(g->now-g.at>TimeUnit.SECONDS.toNanos(18));
        var list=new ArrayList<Member>();list.add(self);
        for(var g:guests.values())list.add(g.member);
        return new View(List.copyOf(list),song,cue,now,revision);
    }
    private void listen(){
        try{
            while(!closed){
                byte[] data=relay.receive();
                try{accept(data);}catch(Exception invalid){/* Ignore unauthenticated or malformed input. */}
            }
        }catch(IOException e){finish("Relay disconnected",false);}
    }
    private void pulse(){
        if(closed)return;
        if(!host&&System.nanoTime()-lastHost>TimeUnit.SECONDS.toNanos(16)){
            finish(state==null?"Expired code or room full":"Host disconnected",true);return;
        }
        try{send(false);}catch(Exception e){finish("Relay disconnected",false);}
    }
    private void send(boolean leave)throws Exception{
        synchronized(sending){
            if(leave||!closed)relay.publish(frame(leave));
        }
    }
    private Cipher cipher(byte[] nonce,int mode)throws Exception{
        var c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));return c;
    }
    private synchronized byte[] frame(boolean leave)throws Exception{
        var buffer=new ByteArrayOutputStream();var out=new DataOutputStream(buffer);
        out.writeLong(id);out.writeLong(++serial);out.writeLong(System.currentTimeMillis());out.writeBoolean(leave);
        if(!leave&&host){
            var current=view();
            out.writeByte(current.members.size());
            int i=0;out.writeLong(0);out.writeUTF(self.name);out.writeUTF(self.face);
            for(var entry:guests.entrySet()){
                out.writeLong(entry.getKey());
                var m=current.members.get(++i);out.writeUTF(m.name);out.writeUTF(m.face);
            }
            Song s=current.song;
            out.writeUTF(s.title);out.writeUTF(s.artist);out.writeUTF(s.station);out.writeLong(s.position+(s.playing?Math.clamp((System.nanoTime()-sampled)/1000000L,0L,500L):0L));out.writeBoolean(s.playing);
            out.writeLong(cue==0?-10000:TimeUnit.NANOSECONDS.toMillis(cue-System.nanoTime()));
            out.writeUTF(s.trackId);out.writeLong(current.revision);
        }else if(!leave){out.writeUTF(self.name);out.writeUTF(self.face);out.writeByte(feedback().ordinal());out.writeLong(reportedRevision);}
        byte[] nonce=random(12);
        byte[] body=cipher(nonce,Cipher.ENCRYPT_MODE).doFinal(buffer.toByteArray());
        buffer.reset();buffer.write(nonce);buffer.write(body);return buffer.toByteArray();
    }
    private synchronized void accept(byte[] encrypted)throws Exception{
        if(closed||encrypted.length<28||encrypted.length>5600)return;
        byte[] plain=cipher(Arrays.copyOf(encrypted,12),Cipher.DECRYPT_MODE).doFinal(encrypted,12,encrypted.length-12);
        var in=new DataInputStream(new ByteArrayInputStream(plain));
        long from=in.readLong(),sequence=in.readLong(),time=in.readLong();
        if(from==id||(!host&&from!=0)||Math.abs(System.currentTimeMillis()-time)>120000||
           sequence<=seen.getOrDefault(from,0L))return;
        if(!seen.containsKey(from)&&seen.size()>=256)return;
        seen.put(from,sequence);
        if(in.readBoolean()){
            if(host)guests.remove(from);else finish("Host ended the party",false);
            return;
        }
        if(host){
            var m=new Member(in.readUTF(),in.readUTF());
            boolean fresh=!guests.containsKey(from);
            if(fresh){
                var users=view().members;
                if(users.size()>=8||users.stream().anyMatch(u->u.name.equalsIgnoreCase(m.name)))return;
            }
            int mark=in.available()>0?in.readUnsignedByte():0;
            long confirmed=in.available()>=8?in.readLong():0L;
            guests.put(from,new Guest(m,System.nanoTime(),mark<Sync.values().length?Sync.values()[mark]:Sync.CONNECTED,confirmed));
            if(fresh)workers.execute(this::pulse);
        }else{
            int count=in.readUnsignedByte();if(count<1||count>8)return;
            var users=new ArrayList<Member>();boolean joined=false;
            for(int i=0;i<count;i++){
                long who=in.readLong();
                var m=new Member(in.readUTF(),in.readUTF());
                if(who==id && m.equals(self))joined=true;
                users.add(m);
            }
            if(!joined)return;
            var track=new Song(in.readUTF(),in.readUTF(),in.readUTF(),in.readLong(),in.readBoolean());
            long left=Math.clamp(in.readLong(),-10000L,10000L);
            if(in.available()>0)track=new Song(track.title,track.artist,track.station,track.position,track.playing,in.readUTF());
            long hostRevision=in.available()>=8?in.readLong():0L;
            lastHost=System.nanoTime();
            long transit=Math.clamp(System.currentTimeMillis()-time,0L,350L);
            long at=lastHost-TimeUnit.MILLISECONDS.toNanos(transit);
            state=new View(List.copyOf(users),track,left<=-3000?0:at+TimeUnit.MILLISECONDS.toNanos(left),at,hostRevision);
        }
    }
    private synchronized void finish(String status,boolean notify){
        if(closed)return;
        reason=status;closed=true;
        if(timer!=null)timer.cancel(false);
        workers.execute(()->{
            try{if(notify)send(true);}catch(Exception ignored){}finally{relay.close();}
        });
    }
    public void close(){finish("Party closed",true);}
}
