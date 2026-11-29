package com.guoche.teyvat_equipment.mixin.recycling;

import com.guoche.teyvat_equipment.recycling.LavaCauldronRecycling;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LavaCauldronBlock.class)
public abstract class LavaCauldronRecyclingMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$recycle(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (LavaCauldronRecycling.tryRecycle(state, level, pos, entity)) ci.cancel();
    }
}
