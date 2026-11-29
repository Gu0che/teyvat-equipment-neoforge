package com.guoche.teyvat_equipment.mixin.combat;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEquipmentSync {
    @Invoker("detectEquipmentUpdates")
    void teyvatEquipment$syncEquipment();
}
