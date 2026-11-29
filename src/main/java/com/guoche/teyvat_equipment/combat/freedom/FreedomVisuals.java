package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** White native wind-charge curls, teal arcs and sparse orange autumn motes. No screen overlay. */
public final class FreedomVisuals {
    private static final DustParticleOptions WIND = new DustParticleOptions(new Vector3f(0.35F, 0.9F, 0.75F), 0.85F);
    private static final DustParticleOptions WINDUP = new DustParticleOptions(new Vector3f(.25F, .9F, .74F), .65F);
    private static final DustParticleOptions AUTUMN = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.12F), 0.7F);
    private FreedomVisuals() { }
    public static void burst(ServerLevel level, Vec3 at, double radius) {
        level.sendParticles(EquipmentRegistries.WIND_GUST.get(), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            level.sendParticles(EquipmentRegistries.WIND_GUST.get(), at.x + Math.cos(a) * radius * 0.65, at.y + (i % 2) * 0.4,
                    at.z + Math.sin(a) * radius * 0.65, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y + 0.3, at.z, 1, 0, 0, 0, 0);
    }
    static void windup(ServerLevel level, Vec3 center, int age, int duration) {
        double progress = (double) age / duration;
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 4; point++) {
                double angle = age * .21 + arm * Math.PI * 2 / 3 + point * .13;
                double radius = 2.7 - 2 * progress - point * .1;
                Vec3 at = center.add(Math.cos(angle) * radius, .25 + point * .28 + progress * .65, Math.sin(angle) * radius);
                Vec3 velocity = center.add(0, 1, 0).subtract(at).normalize().scale(.12);
                level.sendParticles(WINDUP, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
            }
        }
        if (age % 4 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + .15, center.z, 3, 1.2, .15, 1.2, .025);
        }
    }

    static void gather(Level level, Vec3 at, int age, double radius) {
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 3; point++) {
                double angle = age * .5 + arm * Math.PI * 2 / 3 + point * .15;
                double distance = radius * Math.max(.1, 1 - (age % 12) / 12.0) - point * .1;
                level.addParticle(WIND, at.x + Math.cos(angle) * distance, at.y + .15, at.z + Math.sin(angle) * distance,
                        -Math.cos(angle) * .08, .03, -Math.sin(angle) * .08);
            }
        }
    }

    public static void trail(Level level, Vec3 at, int age) {
        double a = age * 0.7;
        level.addParticle(WIND, at.x + Math.cos(a) * 0.5, at.y + 0.2, at.z + Math.sin(a) * 0.5, 0, 0.06, 0);
        if (age % 6 == 0) level.addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, -0.025, 0);
    }
    public static void field(Level level, Vec3 at, int age, double radius, boolean hole) {
        if (age % 3 == 0) for (int i = 0; i < 9; i++) {
            double a = age * 0.07 + i * Math.PI * 2 / 9;
            level.addParticle(WIND, at.x + Math.cos(a) * radius, at.y + 0.15 + (i % 3) * 0.45,
                    at.z + Math.sin(a) * radius, -Math.sin(a) * 0.09, 0.01, Math.cos(a) * 0.09);
            if (!hole && i % 3 == 0) level.addParticle(AUTUMN, at.x + Math.cos(a) * radius * 0.65,
                    at.y + 0.6 + (i % 4) * 0.35, at.z + Math.sin(a) * radius * 0.65, -Math.sin(a) * 0.045, -0.01, Math.cos(a) * 0.045);
        }
        if (hole && age % 5 == 0) level.addParticle(EquipmentRegistries.WIND_GUST.get(), at.x, at.y + 0.3, at.z, 0, 0, 0);
        if (!hole && age == 1) cut(level, at, radius, age);
    }
    public static void cut(Level level, Vec3 at, double radius, int age) {
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + age * 0.1;
            level.addParticle(WIND, at.x + Math.cos(a) * radius, at.y + 0.7, at.z + Math.sin(a) * radius,
                    -Math.sin(a) * 0.25, 0.02, Math.cos(a) * 0.25);
            if (i % 6 == 0) level.addParticle(ParticleTypes.SWEEP_ATTACK, at.x + Math.cos(a) * radius * 0.5,
                    at.y + 0.8, at.z + Math.sin(a) * radius * 0.5, 0, 0, 0);
        }
    }
}
