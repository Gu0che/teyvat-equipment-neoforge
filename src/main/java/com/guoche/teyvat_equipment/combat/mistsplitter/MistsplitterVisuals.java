package com.guoche.teyvat_equipment.combat.mistsplitter;

import com.guoche.teyvat_equipment.entity.MistsplitterFrost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class MistsplitterVisuals {
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(.5F, .8F, 1), .85F);
    private static final DustParticleOptions WINDUP_ICE = new DustParticleOptions(new Vector3f(.48F, .8F, 1F), .65F);

    private MistsplitterVisuals() {}

    static void windup(ServerLevel level, Vec3 center, int age, int duration) {
        double progress = (double) age / duration;
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 4; point++) {
                double angle = age * .21 + arm * Math.PI * 2 / 3 + point * .13;
                double radius = 2.7 - 2 * progress - point * .1;
                Vec3 at = center.add(Math.cos(angle) * radius, .25 + point * .28 + progress * .65, Math.sin(angle) * radius);
                Vec3 velocity = center.add(0, 1, 0).subtract(at).normalize().scale(.12);
                level.sendParticles(WINDUP_ICE, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1, center.z, 4, 1 - progress * .6, .6,
                1 - progress * .6, .025);
    }

    static void erupt(ServerLevel level, Vec3 center) {
        double height = center.y + .3;
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, height, center.z, 12, .5, .25, .5, .08);
        level.sendParticles(ICE, center.x, height, center.z, 6, .5, .25, .5, .08);
        level.sendParticles(ParticleTypes.CLOUD, center.x, height, center.z, 8, .7, .2, .7, .05);
        var pos = BlockPos.containing(center);
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .95F, 1.15F);
        level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .6F, .8F);
    }

    static void cutSound(ServerLevel level, BlockPos pos, int age) {
        boolean even = age % 20 == 0;
        level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .65F, even ? 1.25F : .9F);
        level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, .4F, even ? 1.6F : 1.3F);
    }

    static void finalBloom(ServerLevel level, MistsplitterFrost visual) {
        Vec3 at = visual.position();
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 46, 1.5, 1.2, 1.5, .12);
        level.sendParticles(ICE, at.x, at.y, at.z, 24, 1.5, 1.2, 1.5, .12);
        level.broadcastEntityEvent(visual, MistsplitterFrost.BLOOM_EVENT);
        level.playSound(null, visual.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15F, .85F);
        level.playSound(null, visual.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .85F, .6F);
    }

    public static void petals(Level level, Vec3 center, int age) {
        if (age < 12 ? age % 2 == 0 : age % 3 != 0) return;
        double progress = Math.min(1, age / 12.0);
        double height = center.y + .12 + progress * .2;
        for (int petal = 0; petal < 6; petal++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int point = 1; point <= 5; point++) {
                    Vec3 offset = petalOffset(petal, side, point / 6.0, progress);
                    level.addParticle(ICE, center.x + offset.x, height, center.z + offset.z, 0, .015, 0);
                }
            }
            Vec3 tip = petalOffset(petal, 1, 1, progress);
            level.addParticle(ParticleTypes.SNOWFLAKE, center.x + tip.x, height, center.z + tip.z, 0, .015, 0);
        }
    }

    static Vec3 petalOffset(int petal, int side, double along, double progress) {
        double angle = petal * Math.PI / 3;
        double length = (.24 + 2.76 * along) * progress;
        double width = side * .46 * Math.sin(Math.PI * along) * progress;
        return new Vec3(Math.cos(angle) * length - Math.sin(angle) * width, 0,
                Math.sin(angle) * length + Math.cos(angle) * width);
    }

    public static void eruption(Level level, Vec3 center, int elapsed) {
        if (elapsed >= 6) return;
        for (int crystal = 0; crystal < 6; crystal++) {
            double angle = crystal * Math.PI / 3;
            double radius = .7 + elapsed * .4;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            double y = center.y + .3 + elapsed * .35;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, .16, 0);
            level.addParticle(ICE, x, y - .12, z, 0, .10, 0);
        }
        if (elapsed % 2 != 0) return;
        for (int point = 0; point < 24; point++) {
            double angle = point * Math.PI / 12;
            double radius = (elapsed + 1) * .5;
            level.addParticle(point % 3 == 0 ? ICE : ParticleTypes.SNOWFLAKE, center.x + Math.cos(angle) * radius,
                    center.y + .2, center.z + Math.sin(angle) * radius, Math.cos(angle) * .08, .08, Math.sin(angle) * .08);
        }
    }

    public static void blades(Level level, Vec3 center, float rotation, int age) {
        if (age % 2 != 0) return;
        double yaw = Math.toRadians(rotation);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(forward.z, 0, -forward.x);
        for (int blade = 0; blade < 3; blade++) {
            for (int point = 0; point < 5; point++) {
                double angle = age * .48 + blade * Math.PI * 2 / 3 - point * .18;
                double radius = 2.35 - point * .2;
                Vec3 at = center.add(right.scale(Math.cos(angle) * radius)).add(0, Math.sin(angle) * radius, 0);
                Vec3 velocity = right.scale(-Math.sin(angle) * .2).add(0, Math.cos(angle) * .2, 0).add(forward.scale(.1));
                level.addParticle(point % 2 == 0 ? ICE : ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z,
                        velocity.x, velocity.y, velocity.z);
                if (point == 0 && age % 4 == 0) {
                    level.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, velocity.x * .3, velocity.y * .3, velocity.z * .3);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            double angle = age * .4 + i * Math.PI * 2 / 5;
            level.addParticle(i % 2 == 0 ? ICE : ParticleTypes.SNOWFLAKE, center.x + Math.cos(angle) * 1.9,
                    center.y + (i % 4 - 1.5) * .65, center.z + Math.sin(angle) * 1.9,
                    -Math.sin(angle) * .13, .01, Math.cos(angle) * .13);
        }
        if (age % 10 != 0) return;
        level.addParticle(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = center.add(right.scale(side * 1.35)).add(0, side * .65, 0);
            level.addParticle(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 0, 0, 0);
        }
    }

    public static void bloomRing(Level level, Vec3 center) {
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            level.addParticle(i % 2 == 0 ? ICE : ParticleTypes.ELECTRIC_SPARK, center.x + dx * 1.5, center.y,
                    center.z + dz * 1.5, dx * .65, (i % 3 - 1) * .15, dz * .65);
            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.END_ROD, center.x + dx * 2, center.y, center.z + dz * 2, dx * .2, .12, dz * .2);
            }
        }
        level.addParticle(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 0, 0, 0);
    }
}
