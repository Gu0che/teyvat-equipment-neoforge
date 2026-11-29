package com.guoche.teyvat_equipment.combat.amos;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Bounded native snow, pale-blue edges and crystalline sounds, without new textures or HUD. */
final class AmosVisuals {
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(.42F, .8F, 1), 1.05F);
    private static final DustParticleOptions EDGE = new DustParticleOptions(new Vector3f(.85F, .97F, 1), .7F);
    private static final DustParticleOptions ICICLE_BODY = new DustParticleOptions(new Vector3f(.48F, .84F, 1), 1.7F);
    private static final DustParticleOptions ICICLE_CORE = new DustParticleOptions(new Vector3f(.9F, .99F, 1), 1.45F);
    private AmosVisuals() { }
    private static void dot(ServerLevel level, Vec3 at, boolean edge) {
        level.sendParticles(edge ? EDGE : ICE, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }
    static void retreatTrail(ServerLevel level, Vec3 previous, Vec3 current) {
        for (int i = 0; i < 4; i++) {
            Vec3 at = previous.lerp(current, i / 3.0).add(0, .12, 0);
            dot(level, at, i % 2 == 0);
        }
    }

    static void lotus(ServerLevel level, Vec3 at, long tick) {
        // Six pointed petals and an upright core form a readable ice lotus rather than a dust cloud.
        for (int petal = 0; petal < 6; petal++) {
            double angle = petal * Math.PI / 3, sway = .025 * Math.sin(tick * .1);
            for (int point = 0; point < 5; point++) {
                double t = point / 4.0, radius = .2 + Math.sin(t * Math.PI) * .65;
                double side = Math.sin(t * Math.PI * 2) * .14;
                Vec3 p = at.add(Math.cos(angle) * radius - Math.sin(angle) * side,
                        .18 + t * .65 + sway, Math.sin(angle) * radius + Math.cos(angle) * side);
                dot(level, p, point % 2 == 0);
            }
        }
        for (int i = 0; i < 4; i++) dot(level, at.add(0, .35 + i * .23, 0), true);
    }

    static void shatter(ServerLevel level, Vec3 at, double radius) {
        for (int ray = 0; ray < 12; ray++) {
            double angle = ray * Math.PI / 6;
            for (int point = 1; point <= 3; point++) {
                double r = Math.min(8, radius) * point / 3;
                dot(level, at.add(Math.cos(angle) * r, .12 + .1 * point, Math.sin(angle) * r), point == 3);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + .6, at.z, 18, .6, .4, .6, .07);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .65F, 1.2F);
    }

    static void fieldBoundary(ServerLevel level, Vec3 center, double radius, int age) {
        Vec3 orb = center.add(0, 5, 0);
        level.sendParticles(ICE, orb.x, orb.y, orb.z, 14, .32, .32, .32, .01);
        level.sendParticles(EDGE, orb.x, orb.y, orb.z, 5, .12, .12, .12, .01);
        for (int point = 0; point < 12; point++) {
            double a = point * Math.PI / 6 + age * .01;
            dot(level, center.add(Math.cos(a) * Math.min(16, radius), .1, Math.sin(a) * Math.min(16, radius)), false);
        }
        if (age % 40 == 0) level.playSound(null, orb.x, orb.y, orb.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .28F, 1.5F);
    }

    static void snowfall(ServerLevel level, Vec3 center, double radius, int age) {
        if (age % 5 != 0) return;
        double bounded = Math.min(32, Math.max(0, radius));
        if (bounded <= 0) return;
        for (int i = 0; i < 12; i++) {
            int index = age / 5 * 12 + i;
            double angle = index * 2.399963229728653;
            double reach = bounded * Math.sqrt((i + .5) / 12.0) * .96;
            double height = 2.8 + (index % 7) * .3;
            Vec3 at = center.add(Math.cos(angle) * reach, height, Math.sin(angle) * reach);
            // Count zero supplies a directed initial velocity instead of an upward random spray.
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 0,
                    Math.sin(index * .7) * .015, -.1 - (i % 3) * .015, Math.cos(index * .7) * .015, 1);
        }
    }

    static void icicle(ServerLevel level, Vec3 tip) {
        // A solid-looking 1.5-block crystal, with a broad shoulder and four readable icy faces.
        level.sendParticles(ICICLE_CORE, tip.x, tip.y, tip.z, 1, 0, 0, 0, 0);
        for (int i = 1; i <= 6; i++) {
            double y = i * .22, width = i <= 4 ? i * .085 : (7 - i) * .115;
            level.sendParticles(ICICLE_BODY, tip.x + width, tip.y + y, tip.z, 1, 0, 0, 0, 0);
            level.sendParticles(ICICLE_BODY, tip.x - width, tip.y + y, tip.z, 1, 0, 0, 0, 0);
            level.sendParticles(ICICLE_BODY, tip.x, tip.y + y, tip.z + width, 1, 0, 0, 0, 0);
            level.sendParticles(ICICLE_BODY, tip.x, tip.y + y, tip.z - width, 1, 0, 0, 0, 0);
            if (i % 2 == 0) level.sendParticles(ICICLE_CORE, tip.x, tip.y + y, tip.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ICICLE_CORE, tip.x, tip.y + 1.5, tip.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, tip.x, tip.y + 1.55, tip.z, 2, .12, .12, .12, .012);
    }

    static void iceImpact(ServerLevel level, Vec3 at, double radius) {
        double reach = Math.min(32, Math.max(.1, radius));
        // The burst reaches the damage radius, while its fixed particle count does not grow with it.
        for (int ray = 0; ray < 12; ray++) {
            double angle = ray * Math.PI / 6;
            for (int point = 1; point <= 2; point++) {
                double r = reach * point * .45;
                dot(level, at.add(Math.cos(angle) * r, .1 + .06 * point, Math.sin(angle) * r), point == 2);
            }
            if (ray % 2 == 0) level.sendParticles(ParticleTypes.CRIT,
                    at.x + Math.cos(angle) * reach * .55, at.y + .22, at.z + Math.sin(angle) * reach * .55,
                    0, Math.cos(angle) * .18, .08, Math.sin(angle) * .18, 1);
        }
        for (int point = 0; point < 16; point++) {
            double angle = point * Math.PI / 8;
            dot(level, at.add(Math.cos(angle) * reach, .12, Math.sin(angle) * reach), true);
        }
        level.sendParticles(ICICLE_CORE, at.x, at.y + .3, at.z, 5, .24, .22, .24, .015);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + .25, at.z, 16,
                Math.min(.8, reach * .25), .3, Math.min(.8, reach * .25), .06);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .4F, 1.3F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .16F, 1.8F);
    }

    static void frost(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, count, spread, spread * .35, spread, .035);
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, .6F, 1.2F);
    }
}
