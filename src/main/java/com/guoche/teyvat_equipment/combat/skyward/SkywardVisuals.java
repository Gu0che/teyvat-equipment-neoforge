package com.guoche.teyvat_equipment.combat.skyward;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class SkywardVisuals {
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(.45F, .85F, 1), 1.1F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, .78F, .25F), .85F);
    private static final DustParticleOptions WINDUP_GOLD = new DustParticleOptions(new Vector3f(1, .85F, .4F), .5F);
    private static final DustParticleOptions WINDUP_VIOLET = new DustParticleOptions(new Vector3f(.78F, .68F, 1), .65F);
    private static final double[][] SEAL = {
            {-.22, 0}, {.22, 0}, {-.22, .55}, {.22, .55}, {0, .1}, {0, .3}, {0, .5},
            {-.13, .38}, {.13, .38}, {-.1, .22}, {.1, .22}
    };

    private SkywardVisuals() {
    }

    static void initial(ServerPlayer owner, double radius) {
        castRing(owner.serverLevel(), owner.position(), radius, ICE, 12);
        soulRing(owner.serverLevel(), owner.position(), radius * .65, 6, .06);
        owner.serverLevel().playSound(null, owner.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.65F, 1.25F);
    }

    static void herald(ServerLevel level, Vec3 point, boolean struck, int age) {
        particle(level, ICE, point, new Vec3(0, .01, 0));
        if (age % 2 == 0) {
            particle(level, ParticleTypes.SNOWFLAKE, point, new Vec3(0, .015, 0));
        }
        if (age % 4 == 0) {
            particle(level, ParticleTypes.END_ROD, point.add(0, .08, 0), Vec3.ZERO);
        }
        if (age % 4 == 0) {
            particle(level, ParticleTypes.SOUL, point.add(0, .12, 0), new Vec3(0, .025, 0));
        }
        if (struck) {
            level.sendParticles(ParticleTypes.SOUL, point.x, point.y + .1, point.z, 3, .14, .08, .14, .035);
            level.playSound(null, BlockPos.containing(point), SoundEvents.GLASS_HIT,
                    SoundSource.PLAYERS, 0.35F, 1.6F);
        }
    }

    static void beginBurst(ServerPlayer owner) {
        Vec3 at = owner.position();
        owner.serverLevel().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, .45F, 1.1F);
        windup(owner, 0, 0);
    }

    static void windup(ServerPlayer owner, int age, double progress) {
        var level = owner.serverLevel();
        Vec3 center = owner.position();
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 4; point++) {
                double angle = age * .21 + arm * Math.PI * 2 / 3 + point * .13;
                double radius = 2.7 - 2 * progress - point * .1;
                Vec3 at = center.add(Math.cos(angle) * radius, .25 + point * .28 + progress * .65,
                        Math.sin(angle) * radius);
                particle(level, WINDUP_VIOLET, at, center.add(0, 1, 0).subtract(at).normalize().scale(.12));
                if (point == 0) {
                    particle(level, WINDUP_GOLD, at, Vec3.ZERO);
                    if (age % 4 == 0) {
                        Vec3 inward = center.add(0, 1, 0).subtract(at).normalize().scale(.16);
                        particle(level, ParticleTypes.SOUL, at, inward);
                    }
                }
            }
        }
        if (age % 4 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y + 1, center.z, 3, .7, .7, .7, .15);
        }
    }

    static void burst(ServerPlayer owner, double radius) {
        var level = owner.serverLevel();
        castRing(level, owner.position(), radius, GOLD, 25);
        soulRing(level, owner.position(), radius * .8, 8, .11);
        level.playSound(null, owner.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.7F, 1.3F);
        level.playSound(null, owner.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, 0.65F);
    }

    static void mark(ServerLevel level, LivingEntity victim) {
        Vec3 at = victim.position().add(0, victim.getBbHeight() + .2, 0);
        double yaw = Math.toRadians(victim.getYRot());
        for (double[] point : SEAL) {
            Vec3 stroke = at.add(Math.cos(yaw) * point[0], point[1], Math.sin(yaw) * point[0]);
            particle(level, GOLD, stroke, new Vec3(0, .004, 0));
        }
    }

    static void heal(ServerPlayer player, boolean sound) {
        var level = player.serverLevel();
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(),
                1, 0.2, 0.2, 0.2, 0);
        if (sound) {
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.22F, 1.6F);
        }
    }

    private static void castRing(ServerLevel level, Vec3 center, double radius, DustParticleOptions tint, int flakes) {
        for (int point = 0; point < 32; point++) {
            double angle = point * Math.PI / 16;
            Vec3 at = center.add(Math.cos(angle) * radius, .2, Math.sin(angle) * radius);
            level.sendParticles(tint, at.x, at.y, at.z, 1, 0, .04, 0, 0);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + .8, center.z, flakes, .7, .4, .7, .04);
    }

    private static void soulRing(ServerLevel level, Vec3 center, double radius, int count, double speed) {
        for (int point = 0; point < count; point++) {
            double angle = 2 * Math.PI * point / count;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 at = center.add(out.scale(radius)).add(0, .45, 0);
            particle(level, ParticleTypes.SOUL, at, out.scale(speed).add(0, .06, 0));
        }
    }

    private static void particle(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 velocity) {
        level.sendParticles(particle, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
    }
}
