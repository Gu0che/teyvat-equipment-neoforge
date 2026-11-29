package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.FreedomWind;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

final class FreedomAftermath {
    private FreedomAftermath() {}

    private interface FreedomEffect extends ScheduledEffect {
        @Override default ResourceLocation ability() { return WeaponDefinitions.FREEDOM; }
    }

    static void openHole(ServerPlayer owner, Vec3 center, FreedomTuning.Launch launch, double height, double pull) {
        var level = owner.serverLevel();
        long now = PlayerCombatState.now(owner);
        FreedomWind.spawn(owner, center, FreedomWind.Effect.HOLE, launch.holeRadius(), launch.holeTicks());
        FreedomVisuals.burst(level, center.add(0, .2, 0), launch.holeRadius());
        FreedomForces.pull(owner, center, launch.holeRadius(), height, pull);
        CombatRuntime.schedule(level, new Hole(owner.getUUID(), now, now + launch.holeTicks(),
                center, launch.holeRadius(), height, pull));
    }

    private record Hole(UUID owner, long start, long dueAt, Vec3 center, double radius, double height, double pull)
            implements FreedomEffect {
        @Override
        public void windup(ServerPlayer player, long now) {
            FreedomForces.pull(player, center, radius, height, pull);
            if ((now - start) % 20 == 1) {
                player.serverLevel().playSound(null, BlockPos.containing(center), EquipmentRegistries.WIND_BURST.get(),
                        SoundSource.PLAYERS, .25F, .8F);
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            FreedomForces.pull(player, center, radius, height, pull);
        }
    }

    record AutumnStart(UUID owner, long start, long dueAt, Component name, FreedomTuning.Autumn autumn,
                       double height, float initialDamage, float pulseDamage) implements FreedomEffect {
        @Override
        public void windup(ServerPlayer player, long now) {
            int age = (int) (now - start);
            if (age > 0 && age % 2 == 0) FreedomVisuals.windup(player.serverLevel(), player.position(), age, autumn.windup());
        }

        @Override
        public void resolve(ServerPlayer player) {
            var level = player.serverLevel();
            var center = player.position();
            var wind = FreedomWind.spawn(player, center, FreedomWind.Effect.AUTUMN, autumn.radius(), autumn.duration() + 2);
            level.playSound(null, wind.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .75F, .65F);
            level.playSound(null, wind.blockPosition(), EquipmentRegistries.WIND_BURST.get(), SoundSource.PLAYERS, .45F, .7F);
            hit(player, name, center, autumn.radius(), height, initialDamage);
            FreedomVisuals.burst(level, center.add(0, 1, 0), autumn.radius());
            cutSound(level, center, .9F, .8F);
            for (int age = autumn.interval(); age <= autumn.duration(); age += autumn.interval()) {
                CombatRuntime.schedule(level, new AutumnPulse(owner, dueAt + age, name, center, autumn.radius(),
                        height, pulseDamage, age / autumn.interval(), wind));
            }
        }
    }

    private record AutumnPulse(UUID owner, long dueAt, Component name, Vec3 center, double radius, double height,
                               float damage, int index, FreedomWind wind) implements FreedomEffect {
        @Override
        public void resolve(ServerPlayer player) {
            hit(player, name, center, radius, height, damage);
            var level = player.serverLevel();
            cutSound(level, center, .65F, index % 2 == 0 ? 1.2F : .95F);
            if (!wind.isRemoved()) level.broadcastEntityEvent(wind, (byte) 4);
        }
    }

    private static void hit(ServerPlayer player, Component name, Vec3 center, double radius, double height, float amount) {
        for (var target : FreedomForces.targets(player, center, radius, height)) {
            SkillDamage.hit(player, target, name, amount);
        }
    }

    private static void cutSound(ServerLevel level, Vec3 center, float volume, float pitch) {
        var pos = BlockPos.containing(center);
        level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, volume, pitch);
        level.playSound(null, pos, EquipmentRegistries.WIND_BURST.get(), SoundSource.PLAYERS, volume * .5F, pitch);
    }
}
