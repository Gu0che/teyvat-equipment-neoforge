package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.combat.catalyst.CatalystCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class CombatLifecycle {
    private CombatLifecycle() {
    }

    public static void tickPlayer(ServerPlayer player) {
        CombatDamage.clearMelee(player);
        WeaponSwitchInheritance.observe(player);
        CatalystCombat.tick(player);
    }

    public static void leave(ServerPlayer player) {
        CombatDamage.clearMelee(player);
        WeaponSwitchInheritance.leave(player);
        CatalystCombat.leave(player);
        CombatRuntime.cancelOwner(player);
    }

    public static void unload(ServerLevel level) {
        WeaponSwitchInheritance.unload(level);
        CombatRuntime.unload(level);
    }
}
