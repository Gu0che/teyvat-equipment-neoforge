package com.guoche.teyvat_equipment.combat.moonglow;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class MoonglowVisuals {
    private static final DustParticleOptions WATER = new DustParticleOptions(new Vector3f(.38F, .81F, 1), .55F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, .92F, .66F), .55F);

    private MoonglowVisuals() {}

    static void summon(ServerLevel level, Vec3 origin) {
        level.sendParticles(ParticleTypes.SPLASH, origin.x, origin.y + .3, origin.z, 16, .55, .22, .55, .12);
        ring(level, origin, 1, WATER);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, .45F, 1.2F);
    }

    static void pulse(ServerLevel level, Vec3 origin, boolean enhanced) {
        ring(level, origin, 4, enhanced ? GOLD : WATER);
        level.sendParticles(ParticleTypes.FALLING_WATER, origin.x, origin.y + 1, origin.z, 8, .14, .06, .14, .025);
        level.sendParticles(ParticleTypes.BUBBLE_POP, origin.x, origin.y + 1.35, origin.z, 10, .4, .25, .4, .02);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .35F, 1.5F);
    }

    static void burst(ServerPlayer owner) {
        ring(owner.serverLevel(), owner.position(), 3, WATER);
        owner.serverLevel().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, .6F, 1.2F);
    }

    static void robe(ServerPlayer owner) {
        var level = owner.serverLevel();
        Vec3 origin = owner.position();
        Vec3 look = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 side = new Vec3(look.z, 0, -look.x);
        for (int sign : new int[]{-1, 1}) {
            for (int i = 0; i < 5; i++) {
                Vec3 point = origin.add(side.scale(sign * (.3 + .12 * i))).add(look.scale(-.08 * i))
                        .add(0, 1.35 - .2 * i, 0);
                dust(level, WATER, point);
            }
        }
    }

    static void wave(ServerPlayer owner) {
        owner.serverLevel().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, .3F, 1.6F);
    }

    static void healTrail(ServerLevel level, ServerPlayer from, ServerPlayer to) {
        Vec3 start = from.position().add(0, 1, 0);
        Vec3 end = to.position().add(0, 1, 0);
        for (int i = 1; i <= 6; i++) dust(level, WATER, start.lerp(end, i / 6.0));
    }

    private static void ring(ServerLevel level, Vec3 origin, double radius, DustParticleOptions color) {
        for (int i = 0; i < 24; i++) {
            double angle = Math.TAU * i / 24;
            dust(level, color, origin.add(radius * Math.cos(angle), .15, radius * Math.sin(angle)));
        }
    }

    private static void dust(ServerLevel level, DustParticleOptions particle, Vec3 point) {
        level.sendParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
    }
}
