package com.guoche.teyvat_equipment.client.particle;

/** Tick-owned threshold cues: holding a completed stage never replays its one-shot flash. */
public final class FrostflakeChargeCue {
    public static final int LIFETIME=8;
    private int previous=-1, stage;
    private long lastTick=Long.MIN_VALUE, born=Long.MIN_VALUE;

    public void sample(long tick,int current) {
        if(current<0){clear();return;}
        current=Math.min(2,current);
        // Joining a draw late or resuming after a hidden interval must not replay an old cue.
        if(previous<0 || tick<lastTick || tick-lastTick>2 || current<previous) {
            previous=current;lastTick=tick;stage=0;born=Long.MIN_VALUE;return;
        }
        if(current>previous){stage=current;born=tick;}
        previous=current;lastTick=tick;
    }
    public int stage(){return stage;}
    public double age(double time){return born==Long.MIN_VALUE?-1:time-born;}
    public boolean active(double time){double age=age(time);return age>=0&&age<LIFETIME;}
    public void clear(){previous=-1;stage=0;lastTick=Long.MIN_VALUE;born=Long.MIN_VALUE;}
}
