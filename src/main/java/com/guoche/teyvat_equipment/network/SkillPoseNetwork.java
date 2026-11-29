package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class SkillPoseNetwork {
    public record SkillPose(int entityId, byte pose) implements CustomPacketPayload {
        public static final byte MELEE_ATTACK = 0;
        public static final byte JADE_DASH = 1;
        public static final byte CLAYMORE_SKILL = 2;
        public static final byte CLAYMORE_BURST = 3;
        static final Type<SkillPose> TYPE = new Type<>(TeyvatEquipment.id("skill_pose"));
        static final StreamCodec<RegistryFriendlyByteBuf, SkillPose> CODEC = StreamCodec.of(
                (buffer, packet) -> buffer.writeVarInt(packet.entityId()).writeByte(packet.pose()),
                buffer -> new SkillPose(buffer.readVarInt(), buffer.readByte()));

        @Override
        public Type<SkillPose> type() {
            return TYPE;
        }
    }

    private static Consumer<SkillPose> meleePlayback = pose -> {};

    private SkillPoseNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(SkillPose.TYPE, SkillPose.CODEC, (pose, context) ->
                context.enqueueWork(() -> {
                    if (pose.pose() >= SkillPose.MELEE_ATTACK && pose.pose() <= SkillPose.CLAYMORE_BURST) {
                        meleePlayback.accept(pose);
                    }
                }));
    }

    public static void installMeleePlayback(Consumer<SkillPose> playback) {
        meleePlayback = playback;
    }

    public static void meleeAttack(ServerPlayer player) {
        send(player, SkillPose.MELEE_ATTACK);
    }

    public static void jadeDash(ServerPlayer player) {
        send(player, SkillPose.JADE_DASH);
    }

    public static void claymoreSkill(ServerPlayer player, boolean burst) {
        send(player, burst ? SkillPose.CLAYMORE_BURST : SkillPose.CLAYMORE_SKILL);
    }

    private static void send(ServerPlayer player, byte pose) {
        // Playback depends on each recipient's client, regardless of the server's installed mods.
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SkillPose(player.getId(), pose));
    }
}
