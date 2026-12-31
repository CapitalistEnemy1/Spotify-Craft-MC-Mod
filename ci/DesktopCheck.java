package dev.neonlyrics.lyrics;
public class DesktopCheck {
    public static void main(String[] args) {
        String s=DesktopMedia.SEP;
        String paused=String.join(s,"spotify","Paused","Title","Artist","Album","123000000","11000000");
        String playing=String.join(s,"chrome.instance01","Playing","星の音","Artist","","250000000","1789000");
        var current=DesktopMedia.choose(paused+"\n"+playing+"\n",false);
        check(current.id().equals("chrome.instance01") && current.title().equals("星の音"));
        check(current.duration()==250000 && current.position()==1789 && current.playing());
        check(!DesktopMedia.choose(paused,false).playing());
        check(DesktopMedia.choose("no players",false)==null);
        var apple=DesktopMedia.choose(String.join(s,"Music","playing","O'Clock","A","B","250000","13000"),true);
        check(apple.duration()==250000 && apple.position()==13000 && apple.title().equals("O'Clock"));
        String meta="(<{'xesam:title': <\"Don't Stop\">, 'xesam:artist': <['Artist']>, 'mpris:length': <int64 42000000>}>,)";
        check(DesktopMedia.field(meta,"xesam:title").equals("Don't Stop"));
        check(DesktopMedia.field(meta,"xesam:artist").equals("Artist"));
        check(DesktopMedia.micros(meta,"mpris:length")==42000);
        check(DesktopMedia.field("(<'Playing'>,)","").equals("Playing"));
        check(DesktopMedia.micros("(<int64 4444000>,)","")==4444);
        String active=String.join(s,"spotify","Playing","Track","Band","Album","180000000","9000000");
        check(DesktopMedia.choose(playing+"\n"+active,false).id().equals("spotify"));
        var clock=new DesktopMedia.PositionClock();
        var linux=DesktopMedia.choose(active,false);
        check(clock.sample(linux,5000).position()==9000);
        check(clock.sample(linux,6250).position()==10250);
        check(clock.sample(DesktopMedia.choose(active.replace("9000000","3000000"),false),7500).position()==3000);
        check(clock.sample(DesktopMedia.choose(paused,false),8000).position()==11000);
        check(clock.sample(DesktopMedia.choose(paused,false),9900).position()==11000);
        var mac=DesktopMedia.choose(String.join(s,"Spotify","Playing","星","A","","0","-1"),true);
        check(mac.position()==-1 && mac.album().isEmpty() && mac.playing());
        check(DesktopMedia.choose(active.replace("9000000","unavailable"),false).position()==-1);
        System.out.println("Desktop metadata checks passed");
    }
    static void check(boolean ok){ if(!ok) throw new AssertionError(); }
}
