package com.guoche.teyvat_equipment.mixin.crafting;

import com.guoche.teyvat_equipment.crafting.WeaponExperiencePickup;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ExperienceOrb.class)
public abstract class WeaponExperienceOrbMixin {
    @Shadow private int count;
    @Shadow private int value;

    @WrapMethod(method = "playerTouch")
    private void teyvatEquipment$awardAfterPickup(Player player, Operation<Void> original) {
        int before = count;
        int unitValue = value;
        var weapon = player.getMainHandItem();
        original.call(player);
        // The successful path consumes one unit, even when several orbs were merged.
        if (count < before && player instanceof ServerPlayer owner) {
            WeaponExperiencePickup.completed(owner, weapon, unitValue);
        }
    }
}
