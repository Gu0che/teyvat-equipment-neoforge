package com.guoche.teyvat_equipment.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SonicBoomParticle;
import net.minecraft.client.particle.SpriteSet;

/** Short, deep-blue native shock rings along Equitable Judgment's water stream. */
public final class TomeSonicBoomParticle extends SonicBoomParticle {
    public TomeSonicBoomParticle(ClientLevel level,double x,double y,double z,SpriteSet sprites) {
        super(level,x,y,z,0,sprites);
        setColor(.055F,.24F,.8F);quadSize=.6F;
        lifetime=6;age=1;setSpriteFromAge(sprites);
    }
}
