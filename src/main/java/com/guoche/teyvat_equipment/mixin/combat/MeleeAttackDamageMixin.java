package com.guoche.teyvat_equipment.mixin.combat;

import com.guoche.teyvat_equipment.combat.effect.ChargedMeleeDamage;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class MeleeAttackDamageMixin {
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource teyvatEquipment$chargedMelee(DamageSource source) {
        return ChargedMeleeDamage.forAttack(source, (Player) (Object) this);
    }
}
