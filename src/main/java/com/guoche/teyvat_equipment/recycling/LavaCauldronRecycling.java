package com.guoche.teyvat_equipment.recycling;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Server-only conversion at the lava surface, before vanilla cauldron fire damage. */
public final class LavaCauldronRecycling {
    public static final String PROTECTION_UNTIL = "teyvat_equipment:recycling_fire_protection_until";
    public static final int PROTECTION_TICKS = 100;
    private static final String OUTPUT_MARKER = "teyvat_equipment:recycling_output";
    private LavaCauldronRecycling() {
    }

    public static boolean tryRecycle(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel server) || !state.is(Blocks.LAVA_CAULDRON)
                || !(entity instanceof ItemEntity item) || !item.isAlive()) return false;
        // Use the actual inner opening, so passing over the rim cannot recycle a weapon.
        if (item.getY() >= pos.getY() + .9375 || item.getBoundingBox().maxY <= pos.getY() + .25
                || item.getX() < pos.getX() + .125 || item.getX() > pos.getX() + .875
                || item.getZ() < pos.getZ() + .125 || item.getZ() > pos.getZ() + .875) return false;
        // A configured output may itself be a weapon: never recycle an ejected entity again.
        if (item.getPersistentData().getBoolean(OUTPUT_MARKER)) return false;
        var refund = WeaponRecycling.refund(server, item.getItem());
        if (refund == null) {
            if (!WeaponRecycling.eligible(item.getItem())) return false;
            // Return the original entity, including all stack data, outside the cauldron opening.
            double direction = item.getX() < pos.getX() + .5 ? -1 : 1;
            item.getPersistentData().putLong(PROTECTION_UNTIL, server.getGameTime() + PROTECTION_TICKS);
            item.setPos(pos.getX() + .5 + direction * .75, pos.getY() + 1.1, pos.getZ() + .5);
            item.setDeltaMovement(direction * .2, .32, 0);
            server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5F, 1.2F);
            return true;
        }
        // Remove the input before enqueueing output so repeated collision callbacks cannot award twice.
        item.setItem(ItemStack.EMPTY);
        item.discard();
        RecyclingOutputData.enqueue(server, pos, refund.item(), refund.count());
        server.sendParticles(ParticleTypes.WITCH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 12, .25, .2, .25, .03);
        server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5F, 1.2F);
        server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8F, 1.1F);
        return true;
    }

    static AABB outputArea(BlockPos position) {
        return new AABB(position).inflate(6);
    }

    static int nearbyOutputs(ServerLevel level, BlockPos position) {
        return level.getEntitiesOfClass(ItemEntity.class, outputArea(position),
                entity -> entity.isAlive() && entity.getPersistentData().getBoolean(OUTPUT_MARKER)).size();
    }

    static @Nullable ItemEntity eject(ServerLevel level, BlockPos position, ItemStack stack, double angle) {
        var drop = new ItemEntity(level, position.getX() + .5, position.getY() + 1.1, position.getZ() + .5, stack);
        drop.setDeltaMovement(Math.cos(angle) * .2, .32 + level.random.nextDouble() * .08, Math.sin(angle) * .2);
        drop.setPickUpDelay(10);
        drop.getPersistentData().putBoolean(OUTPUT_MARKER, true);
        drop.getPersistentData().putLong(PROTECTION_UNTIL, level.getGameTime() + PROTECTION_TICKS);
        return level.addFreshEntity(drop) ? drop : null;
    }

    public static void inheritProtection(ItemEntity destination, ItemEntity origin) {
        if (origin.getPersistentData().getBoolean(OUTPUT_MARKER)) destination.getPersistentData().putBoolean(OUTPUT_MARKER, true);
        long until = Math.max(destination.getPersistentData().getLong(PROTECTION_UNTIL),
                origin.getPersistentData().getLong(PROTECTION_UNTIL));
        if (until > destination.level().getGameTime()) destination.getPersistentData().putLong(PROTECTION_UNTIL, until);
    }

    public static boolean protectsFromFire(ItemEntity entity, DamageSource damage) {
        if (!damage.is(DamageTypeTags.IS_FIRE)) return false;
        var data = entity.getPersistentData();
        long until = data.getLong(PROTECTION_UNTIL);
        if (until <= entity.level().getGameTime()) {
            data.remove(PROTECTION_UNTIL);
            return false;
        }
        return true;
    }
}
