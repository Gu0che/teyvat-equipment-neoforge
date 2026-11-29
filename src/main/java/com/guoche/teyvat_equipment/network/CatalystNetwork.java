package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.catalyst.CatalystCombat;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class CatalystNetwork {
    public enum Action {
        START, HOLD, RELEASE, CANCEL
    }

    public record Input(int slot, Action action) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(TeyvatEquipment.id("catalyst_input"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (buffer, input) -> buffer.writeVarInt(input.slot()).writeEnum(input.action()),
                buffer -> new Input(buffer.readVarInt(), buffer.readEnum(Action.class)));

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    public enum Phase {
        CHARGING, CANCELED, NORMAL_SHOT, CHARGED_SHOT, CHARGE_ADVANCE, CHANNELING
    }

    public record Pose(int entityId, int slot, Item weapon, Phase phase, int chargeTicks) implements CustomPacketPayload {
        private static final Type<Pose> TYPE = new Type<>(TeyvatEquipment.id("catalyst_pose"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Phase> PHASE_CODEC = StreamCodec.of(
                (buffer, phase) -> buffer.writeEnum(phase), buffer -> buffer.readEnum(Phase.class));
        private static final StreamCodec<RegistryFriendlyByteBuf, Pose> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Pose::entityId, ByteBufCodecs.VAR_INT, Pose::slot,
                ByteBufCodecs.registry(Registries.ITEM), Pose::weapon,
                PHASE_CODEC, Pose::phase, ByteBufCodecs.VAR_INT, Pose::chargeTicks, Pose::new);

        @Override
        public Type<Pose> type() {
            return TYPE;
        }
    }

    private static Consumer<Pose> playback = pose -> {};

    private CatalystNetwork() {}

    public static void installPoseListener(Consumer<Pose> listener) {
        playback = listener;
    }

    public static void pose(ServerPlayer player, int slot, Item weapon, Phase phase, int chargeTicks) {
        var packet = new Pose(player.getId(), slot, weapon, phase, chargeTicks);
        send(player, packet);
        for (var watcher : player.serverLevel().getChunkSource().chunkMap.getPlayersWatching(player)) send(watcher, packet);
    }

    private static void send(ServerPlayer recipient, Pose packet) {
        if (recipient.connection != null && recipient.connection.isAcceptingMessages()
                && recipient.connection.hasChannel(Pose.TYPE)) {
            PacketDistributor.sendToPlayer(recipient, packet);
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
                .playToServer(Input.TYPE, Input.CODEC, (input, context) -> {
                    if (context.player() instanceof ServerPlayer player) CatalystCombat.input(player, input);
                })
                .playToClient(Pose.TYPE, Pose.CODEC, (pose, context) ->
                        context.enqueueWork(() -> playback.accept(pose)));
    }
}
