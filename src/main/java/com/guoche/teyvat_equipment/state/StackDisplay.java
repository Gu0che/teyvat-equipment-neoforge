package com.guoche.teyvat_equipment.state;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record StackDisplay(double energy, long skillReadyAt, long burstReadyAt) {
    public static final StackDisplay EMPTY = new StackDisplay(0, 0, 0);
    public static final StreamCodec<ByteBuf, StackDisplay> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, StackDisplay::energy,
            ByteBufCodecs.VAR_LONG, StackDisplay::skillReadyAt,
            ByteBufCodecs.VAR_LONG, StackDisplay::burstReadyAt,
            StackDisplay::new);

    public static StackDisplay read(ItemStack stack) {
        return stack.getOrDefault(EquipmentRegistries.DISPLAY.get(), EMPTY);
    }

    static void project(ItemStack stack, StackDisplay display) {
        if (display.equals(read(stack))) {
            return;
        }
        if (display.equals(EMPTY)) {
            stack.remove(EquipmentRegistries.DISPLAY.get());
        } else {
            stack.set(EquipmentRegistries.DISPLAY.get(), display);
        }
    }

    public long remaining(boolean burst, long now) {
        return Math.max(0, (burst ? burstReadyAt : skillReadyAt) - now);
    }
}
