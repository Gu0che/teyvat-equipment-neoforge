package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.TeaChair;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class TeaChairNetwork {
    private TeaChairNetwork() {}

    public record Input(boolean sprint) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(TeyvatEquipment.id("tea_chair_input"));
        static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeBoolean(packet.sprint), buf -> new Input(buf.readBoolean()));
        @Override public Type<Input> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(Input.TYPE, Input.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player
                            && player.getVehicle() instanceof TeaChair chair && chair.ownedBy(player)) {
                        if (payload.sprint) chair.sprint(player);
                        else TeaChair.detach(player);
                    }
                }));
    }
}
