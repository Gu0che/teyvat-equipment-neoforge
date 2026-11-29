package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.input.QuickBurstInput;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class QuickBurstHotbarMixin {
    @WrapOperation(method = "handleKeybinds", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/entity/player/Inventory;selected:I", ordinal = 0))
    private void teyvatEquipment$quickBurst(Inventory inventory, int slot, Operation<Void> original) {
        original.call(inventory, slot);
        QuickBurstInput.selectedHotbarKey(slot);
    }
}
