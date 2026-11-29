package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.pines.PinesRing;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class PinesRingNetwork {
    private static Consumer<PinesRing> playback = ring -> {};

    public record Visual(PinesRing ring) implements CustomPacketPayload {
        public static final Type<Visual> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TeyvatEquipment.MOD_ID, "pines_ring"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Visual> CODEC = StreamCodec.of(
                (buffer, packet) -> packet.ring.write(buffer), buffer -> new Visual(PinesRing.read(buffer)));

        @Override public Type<Visual> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Visual.TYPE, Visual.CODEC,
                (packet, context) -> context.enqueueWork(() -> playback.accept(packet.ring())));
    }

    public static void installListener(Consumer<PinesRing> listener) {
        playback = listener;
    }

    public static void send(ServerLevel level, PinesRing ring) {
        if (!ring.valid()) return;
        var packet = new Visual(ring);
        double range = PinesRing.PARTICLE_RANGE + ring.radius() + 2;
        for (var player : level.players()) {
            if (!(player instanceof FakePlayer) && player.connection.hasChannel(Visual.TYPE)
                    && player.blockPosition().closerToCenterThan(ring.center(), range)) {
                PacketDistributor.sendToPlayer(player, packet);
            }
        }
    }

    private PinesRingNetwork() { }
}
