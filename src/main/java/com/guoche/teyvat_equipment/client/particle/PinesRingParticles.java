package com.guoche.teyvat_equipment.client.particle;

import com.guoche.teyvat_equipment.combat.pines.PinesRing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

public final class PinesRingParticles {
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(.22F, .68F, 1), 1.15F);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(.9F, .97F, 1), 1.05F);

    public static void show(PinesRing ring) {
        var game = Minecraft.getInstance();
        if (!ring.valid() || game.level == null || game.player == null) return;
        var observer = game.player.blockPosition().getCenter();
        double rangeSquared = PinesRing.PARTICLE_RANGE * PinesRing.PARTICLE_RANGE;
        ring.render((x, y, z, white) -> {
            if (observer.distanceToSqr(x, y, z) < rangeSquared) {
                game.level.addParticle(white ? WHITE : ICE, x, y, z, 0, 0, 0);
            }
        });
    }

    private PinesRingParticles() { }
}
