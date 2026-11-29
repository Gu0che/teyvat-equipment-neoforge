package com.guoche.teyvat_equipment.combat.feedback;

import com.guoche.teyvat_equipment.combat.runtime.CriticalMeleeHealing;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Recipient-only sound feedback for committed weapon changes. */
public final class WeaponFeedback {
    private WeaponFeedback() {
    }

    public static @Nullable SoundEvent upgradeSound(ItemStack before, ItemStack after) {
        if (SkillWeapon.definition(before) == null || !after.is(before.getItem())) return null;
        var oldGrowth = WeaponGrowth.read(before);
        var newGrowth = WeaponGrowth.read(after);
        if (newGrowth.enhancement() <= oldGrowth.enhancement() && newGrowth.refinement() <= oldGrowth.refinement()) {
            return null;
        }
        return WeaponGrowth.fullyUpgraded(after) && !WeaponGrowth.fullyUpgraded(before)
                ? EquipmentRegistries.TRANSFORM.get() : EquipmentRegistries.UPGRADE.get();
    }

    public static void notifyUpgrade(ServerPlayer player, @Nullable SoundEvent sound) {
        if (sound != null) player.playNotifySound(sound, SoundSource.PLAYERS, .8F, 1);
    }

    public static void particleAbsorbed(ServerPlayer player) {
        player.playNotifySound(EquipmentRegistries.PARTICLE_ABSORB.get(), SoundSource.PLAYERS, .45F, 1);
    }

    public static boolean charge(ServerPlayer player, ItemStack weapon, double energy) {
        var definition = SkillWeapon.definition(weapon);
        var timing = definition == null ? null : definition.timing();
        if (timing == null) return false;
        var before = PlayerCombatState.read(player, weapon);
        if (!PlayerCombatState.addEnergy(player, weapon, energy)) return false;
        var after = PlayerCombatState.read(player, weapon);
        long now = PlayerCombatState.now(player);
        if (timing.canCast(after.energy(), after.burstReadyAt(), now, true)
                && !timing.canCast(before.energy(), before.burstReadyAt(), now, true)) {
            PlayerCombatState.consumeExpiredBurstCooldown(player, weapon, now);
            readySound(player);
        }
        return true;
    }

    public static void inventoryTick(ServerPlayer player, ItemStack weapon) {
        PlayerCombatState.refresh(player, weapon);
        CriticalMeleeHealing.refreshDisplay(player, weapon);
        long now = PlayerCombatState.now(player);
        if (!PlayerCombatState.consumeExpiredBurstCooldown(player, weapon, now)) return;
        var timing = SkillWeapon.definition(weapon).timing();
        var meters = PlayerCombatState.read(player, weapon);
        if (timing.canCast(meters.energy(), meters.burstReadyAt(), now, true)) readySound(player);
    }

    private static void readySound(ServerPlayer player) {
        player.playNotifySound(EquipmentRegistries.BURST_READY.get(), SoundSource.PLAYERS, .65F, 1);
    }
}
