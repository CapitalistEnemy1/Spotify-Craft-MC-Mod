package dev.neonlyrics.party;

import java.util.function.BooleanSupplier;

public class PartyCheck {
    static void check(boolean b){ if(!b)throw new AssertionError(); }
    static void until(BooleanSupplier ok)throws Exception{
        long end=System.nanoTime()+25_000_000_000L;
        while(!ok.getAsBoolean()){
            if(System.nanoTime()>end)throw new AssertionError("Timeout");
            Thread.sleep(80);
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!args[0].equals("--live-beta"))throw new IllegalArgumentException("Explicit --live-beta required");
        check(!Room.valid("SC18:example.org"));
        var host=new Room.Member("Host","112233".repeat(64));
        var first=new Room.Member("Alex","334455".repeat(64));
        var second=new Room.Member("Sam","");
        try(var room=Room.connect(host,null)){
            check(!room.closed());
            room.song(new Room.Song("Test","Artist","Station",2500,true,"ABCDEFGHIJKLMNOPQRSTUV"));
            String code=room.invite();
            check(Room.valid(code));
            check(!Room.valid(code+"extra"));
            check(!Room.valid("https://example.org"));
            try(var one=Room.connect(first,code);var two=Room.connect(second,code)){
                check(!one.closed()&&!two.closed());
                until(()->one.view()!=null && two.view()!=null && two.view().members().size()==3);
                one.report(one.view(),Room.Sync.WAIT);
                two.report(two.view(),Room.Sync.MATCH);
                until(()->room.label(first).equals("Need link") && room.label(second).equals("In sync"));
                check(one.view().members().contains(host));
                check(two.view().members().contains(first));
                check(two.view().song().station().equals("Station"));
                check(two.view().song().trackId().equals("ABCDEFGHIJKLMNOPQRSTUV"));
                check(two.view().playhead(System.nanoTime())>=2500);
                try(var a=Room.connect(new Room.Member("A",""),code);
                    var b=Room.connect(new Room.Member("B",""),code);
                    var c=Room.connect(new Room.Member("C",""),code);
                    var d=Room.connect(new Room.Member("D",""),code);
                    var e=Room.connect(new Room.Member("E",""),code)){
                    var guests=java.util.List.of(one,two,a,b,c,d,e);
                    until(()->guests.stream().allMatch(g->g.view()!=null&&g.view().members().size()==8));
                    var previous=two.view();
                    room.song(new Room.Song("Next","Artist","",3500,false));
                    check(!room.label(second).equals("In sync"));
                    until(()->guests.stream().allMatch(g->g.view().song().title().equals("Next")&&!g.view().song().playing()));
                    two.report(previous,Room.Sync.MATCH);
                    Thread.sleep(1300);
                    check(!room.label(second).equals("In sync"));
                    two.report(two.view(),Room.Sync.PAUSED);
                    until(()->room.label(second).equals("Paused"));
                    room.song(new Room.Song("Next","Artist","",88000,true));
                    until(()->guests.stream().allMatch(g->g.view().song().playing()&&g.view().song().position()>=88000));
                    room.song(new Room.Song("Next","Artist","",21000,true));
                    until(()->guests.stream().allMatch(g->g.view().song().position()<22000));
                }
                room.song(new Room.Song("Next","Artist","",3500,false));
                room.countdown();
                until(()->one.view().song().title().equals("Next") && one.view().cue()>System.nanoTime());
                two.close();
                until(()->room.view().members().size()==2);
                room.close();
                until(one::closed);
                try(var late=Room.connect(second,code)){until(late::closed);check(late.view()==null && late.reason().contains("Expired"));}
            }
        }
        System.out.println("Eight clients passed, including seek and playback state: face data, song, radio, countdown, leave, close and expired invite");
    }
}
