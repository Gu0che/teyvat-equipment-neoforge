package com.guoche.teyvat_equipment.state;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record PinesDisplay(int hearts, int light, int skillCooldown) {
    public static final PinesDisplay EMPTY = new PinesDisplay(0, -1, 0);
    public static final StreamCodec<ByteBuf, PinesDisplay> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PinesDisplay::hearts, ByteBufCodecs.VAR_INT, PinesDisplay::light,
            ByteBufCodecs.VAR_INT, PinesDisplay::skillCooldown, PinesDisplay::new);
}
