package com.guoche.teyvat_equipment.combat.runtime;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

public final class BetterCombatWeapons {
    private static final class Lookup {
        final Method attributes;
        final Method attacks;

        Lookup() throws ReflectiveOperationException {
            attributes = Class.forName("net.bettercombat.logic.WeaponRegistry")
                    .getMethod("getAttributes", ItemStack.class);
            attacks = attributes.getReturnType().getMethod("attacks");
        }
    }

    private static Lookup lookup;
    private static boolean failed;

    private BetterCombatWeapons() {}

    public static boolean hasAttacks(ItemStack stack) {
        if (failed || !ModList.get().isLoaded("bettercombat")) return false;
        try {
            if (lookup == null) lookup = new Lookup();
            Object preset = lookup.attributes.invoke(null, stack);
            Object sequence = preset == null ? null : lookup.attacks.invoke(preset);
            return sequence != null && Array.getLength(sequence) > 0;
        } catch (ReflectiveOperationException | LinkageError failure) {
            failed = true;
            LogUtils.getLogger().warn("Could not query Better Combat weapon attacks", failure);
            return false;
        }
    }
}
