package com.guoche.teyvat_equipment.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SonicBoomParticle;
import net.minecraft.client.particle.SpriteSet;

/** Native expanding sonic-boom frames, rendered in jade green for Wind Cycling. */
public final class JadeSonicBoomParticle extends SonicBoomParticle {
    public JadeSonicBoomParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, 0, sprites);
        setColor(.22F, 1, .64F);
        quadSize = .85F;
        // The dash lasts about six ticks: start on a visible frame and finish within that window.
        lifetime = 6;
        age = 1;
        setSpriteFromAge(sprites);
    }
}
