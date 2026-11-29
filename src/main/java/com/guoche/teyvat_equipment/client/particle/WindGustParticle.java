package com.guoche.teyvat_equipment.client.particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** The native animated wind-charge gust, also available on 1.20.1. */
public final class WindGustParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    public WindGustParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites; lifetime = 12 + random.nextInt(4); quadSize = 1.0F; setSize(1, 1); setSpriteFromAge(sprites);
    }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_LIT; }
    @Override public int getLightColor(float partialTick) { return 15728880; }
    @Override public void tick() { if (age++ >= lifetime) remove(); else setSpriteFromAge(sprites); }
}
