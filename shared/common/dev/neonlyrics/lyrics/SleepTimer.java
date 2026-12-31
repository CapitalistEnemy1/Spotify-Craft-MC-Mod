package dev.neonlyrics.lyrics;

/** Session-only countdown. All calls run on the Minecraft client thread. */
public final class SleepTimer {
    private static final int[] TIMES={5,10,15,30,45,60,90,120};
    private int index=3;
    private boolean running;
    private long end;
    public void step(int direction){ index=Math.floorMod(index+direction,TIMES.length); }
    public int minutes(){ return TIMES[index]; }
    public boolean running(){ return running; }
    public void start(long now){ end=now+minutes()*60000000000L; running=true; }
    public void cancel(){ running=false; }
    public long remaining(long now){ return running ? Math.max(0L,(end-now+999999999L)/1000000000L):0; }
    public boolean expired(long now){
        if(!running || now-end<0) return false;
        running=false;
        return true;
    }
    public String label(long now){
        long seconds=remaining(now);
        return seconds/60+":"+(seconds%60<10?"0":"")+seconds%60;
    }
}
