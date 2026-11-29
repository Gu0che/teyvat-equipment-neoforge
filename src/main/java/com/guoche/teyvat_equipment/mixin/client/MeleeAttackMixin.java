package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.input.BowDrawInput;
import com.guoche.teyvat_equipment.client.input.CatalystInput;
import com.guoche.teyvat_equipment.client.input.MeleeAttackInput;
import com.guoche.teyvat_equipment.client.input.TranscendenceInput;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MeleeAttackMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$attackInput(CallbackInfoReturnable<Boolean> callback) {
        var client = (Minecraft) (Object) this;
        if (TranscendenceInput.attack(client) || BowDrawInput.attack(client) || CatalystInput.attack(client)) {
            callback.setReturnValue(false);
        } else {
            MeleeAttackInput.nativeAttempt(client);
        }
    }

    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V"))
    private void teyvatEquipment$releaseWithAttackKey(MultiPlayerGameMode mode, Player player, Operation<Void> original) {
        if (!BowDrawInput.isDrawing(player)) original.call(mode, player);
    }

    @WrapOperation(method = "startAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean teyvatEquipment$swingAtBlock(MultiPlayerGameMode mode, BlockPos pos, Direction face,
                                                  Operation<Boolean> original) {
        var client = (Minecraft) (Object) this;
        if (!MeleeAttackInput.eligible(client)) return original.call(mode, pos, face);
        if (mode.isDestroying()) mode.stopDestroyBlock();
        client.player.resetAttackStrengthTicker();
        return false;
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$skipHeldMining(boolean held, CallbackInfo callback) {
        var client = (Minecraft) (Object) this;
        if (held && (TranscendenceInput.holds(client) || BowDrawInput.holdsBow(client)
                || CatalystInput.holds(client) || MeleeAttackInput.eligible(client))) {
            if (client.gameMode.isDestroying()) client.gameMode.stopDestroyBlock();
            callback.cancel();
        }
    }
}
