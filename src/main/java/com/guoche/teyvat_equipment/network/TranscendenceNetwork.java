package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceAbility;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class TranscendenceNetwork {
    private TranscendenceNetwork() {}

    public record Attack(int action, int slot, int sequence) implements CustomPacketPayload {
        public static final Type<Attack> TYPE = new Type<>(TeyvatEquipment.id("transcendence_attack"));
        static final StreamCodec<RegistryFriendlyByteBuf, Attack> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeByte(payload.action);
                    buf.writeByte(payload.slot);
                    buf.writeVarInt(payload.sequence);
                }, buf -> new Attack(buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readVarInt()));

        @Override public Type<Attack> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(Attack.TYPE, Attack.CODEC, (packet, context) ->
                context.enqueueWork(() -> {
                    var commands = TranscendenceAbility.Input.values();
                    if (packet.action < commands.length && packet.slot < 9 && packet.sequence >= 0
                            && context.player() instanceof ServerPlayer player) {
                        TranscendenceAbility.input(player, commands[packet.action], packet.slot, packet.sequence);
                    }
                }));
    }
}
