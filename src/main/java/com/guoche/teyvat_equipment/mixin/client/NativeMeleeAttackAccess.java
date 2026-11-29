package com.guoche.teyvat_equipment.mixin.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface NativeMeleeAttackAccess {
    @Invoker("startAttack")
    boolean teyvatEquipment$startMeleeAttack();
}
