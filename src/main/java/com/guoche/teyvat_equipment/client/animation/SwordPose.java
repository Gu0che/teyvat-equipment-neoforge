package com.guoche.teyvat_equipment.client.animation;

/** Full original slash with one finishing flower; selection raises the blade through a slow half-turn at the grip. */
public final class SwordPose {
    public static final int EQUIP_TICKS=16, FLOWER_TICKS=8, MIN_PAUSE_TICKS=5;
    private static final int THIRD_EQUIP_TICKS = 8;
    public record Frame(float swing,float x,float y,float z,float yaw,float pitch,float roll,float tailYaw,
            float nativeEquipWeight,float flower,float weight,float draw,boolean nativeSlash) { }
    public static final Frame REST=new Frame(0,0,0,0,0,0,0,0,1,0,0,-1,false);
    public static final class Motion {
        private net.minecraft.world.item.Item item;
        private int slot=-1;
        private boolean equipping,attacking;
        private long started;
        private int attackTicks=6,pauseTicks=9;
        public void tick(net.minecraft.world.item.Item selected,int selectedSlot,boolean eligible,boolean strike,
                long now,int cooldownTicks,int nativeSwingTicks) {
            if(item!=selected||slot!=selectedSlot){item=selected;slot=selectedSlot;cancel();equipping=eligible;started=now;}
            if(!eligible){cancel();return;}
            if(strike) {
                attackTicks=Math.max(1,nativeSwingTicks);
                pauseTicks=Math.max(MIN_PAUSE_TICKS,Math.max(1,cooldownTicks)-attackTicks+2);
                attacking=true;equipping=false;started=now;
            }
            if(attacking&&now-started>=duration())attacking=false;
            if(equipping&&now-started>=EQUIP_TICKS)equipping=false;
        }
        private int duration(){return attackTicks+pauseTicks+FLOWER_TICKS;}
        public boolean ready(long now){return !attacking||now-started>=attackTicks;}
        public Frame frame(long now,float partial) {
            float age=Math.max(0,now-started+clamp(partial));
            if(attacking&&age<duration()) {
                if(age<attackTicks)return nativeCut(age/attackTicks);
                if(age<attackTicks+pauseTicks)return new Frame(0,0,0,0,0,0,0,0,1,0,1,-1,false);
                float p=(age-attackTicks-pauseTicks)/FLOWER_TICKS;
                return flourish(p);
            }
            if(equipping&&age<EQUIP_TICKS) {
                float p=age/EQUIP_TICKS;
                float rise=smooth(p);
                float lift=-(.10F+.04F)*(1-rise)+.22F*(float)Math.sin(Math.PI*rise);
                return new Frame(0,0,lift,0,0,0,0,0,0,0,1-smooth((p-.7F)/.3F),p,false);
            }
            return REST;
        }
        public boolean active(long now,float partial) {
            float age=now-started+clamp(partial);
            return attacking&&age<duration()||equipping&&age<EQUIP_TICKS;
        }
        public void cancel(){equipping=attacking=false;}
    }
    public static Frame thirdPerson(Frame frame) {
        if (frame.draw() < 0) return frame;
        float progress = frame.draw() * EQUIP_TICKS / THIRD_EQUIP_TICKS;
        return progress < 1 ? flourish(progress) : REST;
    }

    private static Frame flourish(float progress) {
        return new Frame(0, 0, 0, 0, 0, 0, 0, 0, 1, 360 * smooth(progress),
                1 - smooth((progress - .7F) / .3F), -1, false);
    }

    public static Frame nativeCut(float swing) {
        float root=(float)Math.sin(Math.sqrt(swing)*Math.PI);
        return new Frame(swing,-.4F*root,.2F*(float)Math.sin(Math.sqrt(swing)*Math.PI*2),
                -.2F*(float)Math.sin(swing*Math.PI),45-20*(float)Math.sin(swing*swing*Math.PI),
                -80*root,-20*root,-45,1,0,1,-1,true);
    }
    private static float clamp(float n){return Math.max(0,Math.min(1,n));}
    private static float smooth(float n){float t=clamp(n);return t*t*(3-2*t);}
    private SwordPose() { }
}
