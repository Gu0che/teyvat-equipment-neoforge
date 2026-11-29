package com.guoche.teyvat_equipment.combat.raiden;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.EnergyHarvest;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.RaidenEffect;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.guoche.teyvat_equipment.combat.raiden.RaidenAbility.Session;

final class RaidenBurst {
    private RaidenBurst() {}

    private static final double DREAM_ANGLE = Math.cos(Math.toRadians(95));
    static final ResourceLocation DREAM_RESISTANCE = TeyvatEquipment.id("dreamsword_resistance");
    private static final int DREAM_TICKS = 140;
    private static final int TEAR_DELAY = 7;
    static void dreamSlash(ServerPlayer owner, Session state, long now) {
        if (now == state.lastVisual) return;
        state.lastVisual = now;
        var origin = owner.position();
        var facing = RaidenAbility.facing(owner);
        slashVisual(owner, 5, origin, facing, 16);
        RaidenVisuals.burst(owner.serverLevel(), origin, facing);
        if (state.slashes >= 10 || now < state.nextSlash) return;
        state.nextSlash = now + 12;
        state.slashes++;
        if (!RaidenAbility.strike(owner, state.burst.name(), origin, 8.5, state.burst.follow(), target -> {
            var offset = target.position().subtract(origin).multiply(1, 0, 1);
            return offset.lengthSqr() > 0 && offset.normalize().dot(facing) >= DREAM_ANGLE;
        }).isEmpty()) restoreEnergy(owner, state, now);
    }

    static void restoreEnergy(ServerPlayer owner, Session state, long now) {
        if (state.waves >= 5 || now < state.nextWave) return;
        state.waves++;
        state.nextWave = now + 20;
        for (var ally : owner.serverLevel().players()) {
            if (RaidenAbility.nearbyAlly(owner, ally)) EnergyHarvest.restore(ally, 5);
        }
    }

    static boolean active(ServerPlayer owner, Session state, long now) {
        return state != null && state.burst != null && state.until > now && owner.getMainHandItem() == state.burst.stack;
    }

    private static void slashVisual(ServerPlayer owner, int mode, Vec3 origin, Vec3 facing, int life) {
        RaidenEffect.spawn(owner, mode, origin.add(facing.scale(3)).add(0, 1.35, 0), life)
                .setYRot((float) Math.toDegrees(Math.atan2(-facing.x, facing.z)));
    }

    record Burst(ItemStack stack, Component name, Vec3 origin, Vec3 facing, float initial, float follow) {}

    record Draw(UUID owner, long dueAt, Session state, Burst cast) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return WeaponDefinitions.RAIDEN; }

        @Override public void resolve(ServerPlayer player) {
            if (state.draw != null) state.draw.discard();
            state.draw = null;
            if (player.getMainHandItem() != cast.stack) return;
            state.burst = cast;
            state.until = dueAt + DREAM_TICKS;
            state.nextSlash = state.nextWave = 0;
            state.slashes = state.waves = 0;
            state.lastVisual = Long.MIN_VALUE;
            cast.stack.set(EquipmentRegistries.DREAMSWORD_UNTIL.get(), state.until);
            state.resistance = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            state.resistance.addTransientModifier(new AttributeModifier(DREAM_RESISTANCE, .5,
                    AttributeModifier.Operation.ADD_VALUE));
            slashVisual(player, 2, cast.origin, cast.facing, 24);
            CombatRuntime.schedule(player.serverLevel(), new Tear(owner, dueAt + TEAR_DELAY, state, cast));
        }
    }

    private record Tear(UUID owner, long dueAt, Session state, Burst cast) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return WeaponDefinitions.RAIDEN; }

        @Override public void resolve(ServerPlayer player) {
            if (state.burst != cast || !active(player, state, PlayerCombatState.now(player))) return;
            RaidenVisuals.burst(player.serverLevel(), cast.origin, cast.facing);
            RaidenAbility.strike(player, cast.name, cast.origin, 11, cast.initial,
                    target -> RaidenAbility.rectangle(target, cast.origin, cast.facing, 1.5, 9, 6));
        }
    }
}
