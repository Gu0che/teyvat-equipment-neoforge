package com.guoche.teyvat_equipment.combat.pines;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.PinesSword;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import com.guoche.teyvat_equipment.combat.pines.PinesAbility.Cast;
import com.guoche.teyvat_equipment.combat.pines.PinesAbility.Session;

final class PinesScheduledEffects {
    private PinesScheduledEffects() {}

    interface Effect extends ScheduledEffect {
        @Override default ResourceLocation ability() { return WeaponDefinitions.PINES; }
    }

    record Slash(UUID owner, long dueAt, Vec3 origin, Vec3 direction, double radius, boolean held) implements Effect {
        @Override public void windup(ServerPlayer player, long now) { animate(player, (int) (now - dueAt + 5)); }
        @Override public void resolve(ServerPlayer player) { animate(player, 5); }
        private void animate(ServerPlayer player, int step) {
            if (step >= 0) PinesVisuals.slashSweep(player.serverLevel(), origin, direction, radius, held, step);
        }
    }

    record IceStrike(UUID owner, long dueAt, PinesSword sword, Vec3 impact, Cast cast, Session state) implements Effect {
        @Override public void windup(ServerPlayer player, long now) {
            int flight = (int) (now - dueAt + 8);
            if (flight > 0) {
                sword.flyTo(impact.add(0, .5, 0), flight / 8.0);
                PinesVisuals.iceTrail(player.serverLevel(), sword.position());
            }
        }
        @Override public void resolve(ServerPlayer player) {
            if (sword.isRemoved()) return;
            PinesAbility.damageArea(player, state, cast, impact, 2.5, cast.blade());
            PinesVisuals.iceImpact(player.serverLevel(), impact);
            sword.discard();
        }
    }

    record BlastWaves(UUID owner, long dueAt, Vec3 center) implements Effect {
        @Override public void windup(ServerPlayer player, long now) {
            long age = now - dueAt + 12;
            if (age > 0 && age % 3 == 0) PinesVisuals.wave(player.serverLevel(), center, PinesAbility.BLAST_RADIUS, (int) age / 3);
        }
        @Override public void resolve(ServerPlayer player) { PinesVisuals.wave(player.serverLevel(), center, PinesAbility.BLAST_RADIUS, 4); }
    }
}
