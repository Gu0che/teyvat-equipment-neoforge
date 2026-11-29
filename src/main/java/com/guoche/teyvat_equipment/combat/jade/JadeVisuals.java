package com.guoche.teyvat_equipment.combat.jade;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class JadeVisuals {
    private static final DustParticleOptions JADE = new DustParticleOptions(new Vector3f(.18F, .95F, .65F), 1.1F);
    private static final DustParticleOptions EDGE = new DustParticleOptions(new Vector3f(.72F, 1, .9F), .7F);
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(.025F, .065F, .06F), .9F);


    private static final DustParticleOptions GUARD = new DustParticleOptions(new Vector3f(.35F, 1, .65F), 1);
    private static final DustParticleOptions AURA_CYAN = new DustParticleOptions(new Vector3f(.1F, .95F, .85F), 1.1F);
    private static final DustParticleOptions AURA_BLACK = new DustParticleOptions(new Vector3f(.015F, .025F, .03F), 1.25F);
    private static final DustParticleOptions WINDUP_JADE = new DustParticleOptions(new Vector3f(.08F, .8F, .6F), .75F);
    private static final DustParticleOptions WINDUP_DARK = new DustParticleOptions(new Vector3f(.025F, .07F, .055F), .9F);

    private JadeVisuals() {
    }

    /** Paired cyan/black wisps remain on the body only while the burst controller is active. */
    public static void aura(ServerLevel level, Vec3 at, long tick) {
        for (int i = 0; i < 6; i++) {
            double angle = tick * .22 + i * Math.PI / 3, radius = .45 + .12 * Math.sin(angle * 2);
            double y = .25 + (i % 3) * .55;
            level.sendParticles(AURA_CYAN, at.x + Math.cos(angle) * radius, at.y + y, at.z + Math.sin(angle) * radius, 1, 0, .06, 0, .01);
            level.sendParticles(AURA_BLACK, at.x - Math.cos(angle) * radius, at.y + y + .12, at.z - Math.sin(angle) * radius, 1, 0, .08, 0, .01);
        }
    }

    public static void begin(ServerLevel level, Vec3 at, Vec3 direction) {
        level.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                SoundSource.PLAYERS, .4F, 1.2F);
        ring(level, at.add(0, 1, 0), direction, .7, 20);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .55F, .65F);
    }

    static void impulse(ServerLevel level, Vec3 at) {
        level.sendParticles(EquipmentRegistries.JADE_SONIC_BOOM.get(), at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    public static void trail(ServerLevel level, Vec3 from, Vec3 to, Vec3 direction) {
        Vec3 side = new Vec3(direction.z, 0, -direction.x);
        int steps = Math.min(16, Math.max(1, (int)Math.ceil(from.distanceTo(to) / .22)));
        for (int i = 0; i <= steps; i++) {
            Vec3 center = from.lerp(to, (double)i / steps).add(0, 1, 0);
            double phase = center.dot(direction) * 3.5;
            for (int blade = 0; blade < 2; blade++) {
                double angle = phase + blade * Math.PI;
                Vec3 at = center.add(side.scale(Math.cos(angle) * .65)).add(0, Math.sin(angle) * .65, 0);
                level.sendParticles(JADE, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                Vec3 edge = center.add(side.scale((blade == 0 ? 1 : -1) * .3)).add(0, (blade == 0 ? .2 : -.2), 0);
                level.sendParticles(EDGE, edge.x, edge.y, edge.z, 1, 0, 0, 0, 0);
            }
        }
        ring(level, to.add(0, 1, 0), direction, .55, 12);
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + .3, to.z, 2, .15, .1, .15, .01);
    }

    public static void finish(ServerLevel level, Vec3 at, Vec3 direction) {
        ring(level, at.add(0, 1, 0), direction, .8, 20);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, .3F, 1.5F);
    }

    static void hit(ServerLevel level, Vec3 feet, Vec3 at) {
        level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + .7, feet.z, 8, .175, .35, .175, .02);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 7, .25, .3, .25, .07);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, .45F, 1.25F);
    }

    private static void impactSound(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, .65F, .8F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, .9F, .65F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .55F, .6F);
    }

    private static void plungeImpact(ServerLevel level, Vec3 at, double radius) {
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + .12, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + .2, at.z, 12, .35, .12, .35, .18);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .12, at.z, 8, .5, .08, .5, .06);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * i / 4, x = Math.cos(angle), z = Math.sin(angle);
            double reach = radius * (i % 2 == 0 ? .65 : .48);
            double height = i % 2 == 0 ? 1.8 : 1.2;
            for (int j = 0; j < 6; j++) {
                double t = j / 5.0, r = reach + .25 * t;
                // Narrow bright edge beside a dark core; the pair meets at the spear tip.
                double width = .12 * (1 - t);
                level.sendParticles(j % 2 == 0 ? SHADOW : JADE, at.x + x * r, at.y + .08 + height * t, at.z + z * r, 1, 0, 0, 0, 0);
                level.sendParticles(EDGE, at.x + x * r - z * width, at.y + .08 + height * t, at.z + z * r + x * width, 1, 0, 0, 0, 0);
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * i / 8;
            level.sendParticles(JADE, at.x + Math.cos(angle) * .65, at.y + .1, at.z + Math.sin(angle) * .65, 1, 0, 0, 0, 0);
        }
    }

    /** Three short, fixed-origin samples expand the shock front, without following the player. */
    private static void plungeWave(ServerLevel level, Vec3 at, double radius, int step) {
        double r = radius * step / 3.0;
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * i / 12, x = Math.cos(angle), z = Math.sin(angle);
            level.sendParticles(JADE, at.x + x * r, at.y + .12, at.z + z * r, 0, x, .08, z, .08);
            if (i % 2 == 0) level.sendParticles(EDGE, at.x + x * r, at.y + .2, at.z + z * r, 0, x, .12, z, .06);
        }
    }

    static void beginBurst(ServerPlayer player) {
        Vec3 at = player.position();
        player.serverLevel().playSound(null, at.x, at.y, at.z,
                SoundEvents.ENDERMAN_AMBIENT, SoundSource.PLAYERS, .45F, .7F);
        windup(player, 0, 0);
    }

    static void windup(ServerPlayer player, int age, double progress) {
        var level = player.serverLevel();
        Vec3 center = player.position();
        double radius = .4 + progress * (progress >= .8 ? 2.2 : 1.2);
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 4; point++) {
                double angle = age * .21 + arm * Math.PI * 2 / 3 + point * .13;
                Vec3 at = center.add(Math.cos(angle) * radius, .2 + point * .42, Math.sin(angle) * radius);
                Vec3 velocity = at.subtract(center.add(0, .8, 0)).normalize().scale(.12);
                level.sendParticles(point % 2 == 0 ? WINDUP_DARK : WINDUP_JADE,
                        at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
            }
        }
    }

    static void resolveBurst(ServerPlayer player) {
        var level = player.serverLevel();
        Vec3 at = player.position();
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                SoundSource.PLAYERS, .6F, .8F);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .7, at.z, 8, .35, .35, .35, .02);
        for (int i = 0; i < 24; i++) {
            double angle = 2 * Math.PI * i / 24;
            level.sendParticles(GUARD, at.x + Math.cos(angle), at.y + 1 + Math.sin(angle) * .8,
                    at.z + Math.sin(angle), 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + .5, at.z, 5, .3, .3, .3, .02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .3F, 1.3F);
    }

    static void mask(ServerPlayer player) {
        Vec3 forward = player.getLookAngle();
        Vec3 horizontal = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 side = new Vec3(horizontal.z, 0, -horizontal.x);
        Vec3 up = forward.cross(side).normalize();
        // Center the flash ahead of the camera, where it can be read in first person.
        Vec3 center = player.getEyePosition().add(forward.scale(1.65)).add(up.scale(.15));
        ServerLevel level = player.serverLevel();
        Vec3 chin = center.add(up.scale(-.30));
        for (int sign : new int[] {-1, 1}) {
            Vec3 cheek = center.add(side.scale(sign * .35)).add(up.scale(-.08));
            Vec3 brow = center.add(side.scale(sign * .31)).add(up.scale(.19));
            Vec3 horn = center.add(side.scale(sign * .49)).add(up.scale(.44));
            Vec3 eyeInner = center.add(side.scale(sign * .09)).add(up.scale(.03));
            Vec3 eyeOuter = center.add(side.scale(sign * .27)).add(up.scale(.10));
            maskStroke(level, JADE, chin, cheek, 5);
            maskStroke(level, JADE, cheek, brow, 5);
            maskStroke(level, JADE, brow, horn, 5);
            maskStroke(level, SHADOW, brow, center.add(up.scale(.17)), 5);
            maskStroke(level, EDGE, eyeInner, eyeOuter, 4);
        }
    }

    private static void maskStroke(ServerLevel level, DustParticleOptions color, Vec3 from, Vec3 to, int points) {
        for (int point = 0; point < points; point++) {
            Vec3 at = from.lerp(to, point / (double) (points - 1));
            level.sendParticles(color, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    private record Wave(Vec3 origin, double radius, int step, long dueAt) {}

    static final class Impacts {
        private final Deque<Wave> waves = new ArrayDeque<>();
        private long budgetTick = Long.MIN_VALUE;
        private int remaining;

        void land(ServerLevel level, Vec3 origin, double radius) {
            radius = Math.clamp(radius, .5, 8);
            impactSound(level, origin);
            if (reserve(level, 133)) {
                plungeImpact(level, origin, radius);
            }
            for (int step = 1; step <= 3; step++) {
                waves.addLast(new Wave(origin, radius, step, level.getGameTime() + 2L * step));
            }
        }

        void tick(ServerLevel level) {
            Iterator<Wave> pending = waves.iterator();
            while (pending.hasNext()) {
                Wave wave = pending.next();
                if (level.getGameTime() >= wave.dueAt()) {
                    pending.remove();
                    if (reserve(level, 36)) {
                        plungeWave(level, wave.origin(), wave.radius(), wave.step());
                    }
                }
            }
        }

        boolean idle(ServerLevel level) {
            return waves.isEmpty() && budgetTick != level.getGameTime();
        }

        private boolean reserve(ServerLevel level, int count) {
            if (budgetTick != level.getGameTime()) {
                budgetTick = level.getGameTime();
                remaining = 1000;
            }
            if (remaining < count) {
                return false;
            }
            remaining -= count;
            return true;
        }
    }

    private static void ring(ServerLevel level, Vec3 center, Vec3 direction, double radius, int points) {
        Vec3 side = new Vec3(direction.z, 0, -direction.x);
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            Vec3 p = center.add(side.scale(Math.cos(a) * radius)).add(0, Math.sin(a) * radius, 0);
            level.sendParticles(EDGE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
