package com.guoche.teyvat_equipment.mixin.combat;

import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MeleeSwingMixin {
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;swingTime:I",
                    opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void teyvatEquipment$chargedMainHandSwing(InteractionHand hand, boolean updateSelf, CallbackInfo callback) {
        if (hand == InteractionHand.MAIN_HAND && (Object) this instanceof ServerPlayer player) {
            CombatRuntime.chargedSwing(player);
        }
    }
}
