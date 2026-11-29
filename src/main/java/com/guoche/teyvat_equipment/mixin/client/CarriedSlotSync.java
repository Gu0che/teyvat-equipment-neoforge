package com.guoche.teyvat_equipment.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface CarriedSlotSync {
    @Invoker("ensureHasSentCarriedItem")
    void teyvatEquipment$syncCarriedSlot();
}
