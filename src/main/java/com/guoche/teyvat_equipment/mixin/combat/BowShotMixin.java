package com.guoche.teyvat_equipment.mixin.combat;

import com.guoche.teyvat_equipment.item.EquipmentBow;
import com.guoche.teyvat_equipment.network.BowDrawNetwork;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileWeaponItem.class)
public abstract class BowShotMixin {
    @ModifyExpressionValue(method = "shoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean teyvatEquipment$confirmBowShot(boolean spawned, @Local(argsOnly = true, ordinal = 0) LivingEntity shooter,
                                                  @Local(argsOnly = true) ItemStack weapon,
                                                  @Share("announced") LocalBooleanRef announced) {
        if (spawned && !announced.get() && weapon.getItem() instanceof EquipmentBow
                && shooter instanceof ServerPlayer player && player.getUseItem() == weapon
                && player.getMainHandItem() == weapon) {
            announced.set(true);
            BowDrawNetwork.confirmShot(player, weapon);
        }
        return spawned;
    }
}
