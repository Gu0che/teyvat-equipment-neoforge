package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import java.util.function.IntConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class QuickBurstNetwork {
    public record Request(int slot, int pressId) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(TeyvatEquipment.id("quick_burst"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Request::slot, ByteBufCodecs.VAR_INT, Request::pressId, Request::new);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Accepted(int pressId) implements CustomPacketPayload {
        static final Type<Accepted> TYPE = new Type<>(TeyvatEquipment.id("quick_burst_accepted"));
        static final StreamCodec<RegistryFriendlyByteBuf, Accepted> CODEC = ByteBufCodecs.VAR_INT.map(
                Accepted::new, Accepted::pressId).cast();

        @Override
        public Type<Accepted> type() {
            return TYPE;
        }
    }

    private static IntConsumer accepted = pressId -> {};

    private QuickBurstNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
                .playToServer(Request.TYPE, Request.CODEC, (request, context) -> {
                    if (context.player() instanceof ServerPlayer player && CombatRuntime.quickBurst(player, request.slot())) {
                        if (player.connection.hasChannel(Accepted.TYPE)) {
                            PacketDistributor.sendToPlayer(player, new Accepted(request.pressId()));
                        }
                    }
                })
                .playToClient(Accepted.TYPE, Accepted.CODEC, (reply, context) -> accepted.accept(reply.pressId()));
    }

    public static void installAcceptedListener(IntConsumer listener) {
        accepted = listener;
    }
}
