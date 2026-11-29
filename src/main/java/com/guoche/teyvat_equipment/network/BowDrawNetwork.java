package com.guoche.teyvat_equipment.network;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.item.EquipmentBow;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BowDrawNetwork {
    private BowDrawNetwork() {
    }

    public record Draw(int slot, boolean start) implements CustomPacketPayload {
        public static final Type<Draw> TYPE = new Type<>(TeyvatEquipment.id("bow_draw"));
        static final StreamCodec<RegistryFriendlyByteBuf, Draw> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Draw::slot, ByteBufCodecs.BOOL, Draw::start, Draw::new);

        @Override
        public Type<Draw> type() {
            return TYPE;
        }
    }

    public record Released(int entityId, int slot, Item weapon) implements CustomPacketPayload {
        private static final Type<Released> TYPE = new Type<>(TeyvatEquipment.id("bow_shot"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Released> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Released::entityId, ByteBufCodecs.VAR_INT, Released::slot,
                ByteBufCodecs.registry(Registries.ITEM), Released::weapon, Released::new);

        @Override
        public Type<Released> type() {
            return TYPE;
        }
    }

    private static Consumer<Released> playback = packet -> {};

    public static void installReleasedListener(Consumer<Released> listener) {
        playback = listener;
    }

    private static final ResourceLocation SHOT_CONFIRMATION = TeyvatEquipment.id("bow_shot");

    public static void confirmShot(ServerPlayer player, ItemStack weapon) {
        // The post-tick sends after vanilla clears the draw flag.
        CombatRuntime.schedule(player.serverLevel(), new ShotConfirmation(player.getUUID(),
                PlayerCombatState.now(player), player.getInventory().selected, weapon));
    }

    private record ShotConfirmation(UUID owner, long dueAt, int slot, ItemStack weapon) implements ScheduledEffect {
        @Override
        public ResourceLocation ability() {
            return SHOT_CONFIRMATION;
        }

        @Override
        public void resolve(ServerPlayer player) {
            if (player.getInventory().selected == slot && player.getMainHandItem() == weapon && !player.isUsingItem()) {
                sendReleased(player, slot, weapon.getItem());
            }
        }
    }

    private static void sendReleased(ServerPlayer player, int slot, Item weapon) {
        var packet = new Released(player.getId(), slot, weapon);
        sendReleased(player, packet);
        for (ServerPlayer watcher : player.serverLevel().getChunkSource().chunkMap.getPlayersWatching(player)) {
            sendReleased(watcher, packet);
        }
    }

    private static void sendReleased(ServerPlayer recipient, Released packet) {
        if (recipient.connection != null && recipient.connection.isAcceptingMessages()
                && recipient.connection.hasChannel(Released.TYPE)) {
            PacketDistributor.sendToPlayer(recipient, packet);
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
                .playToServer(Draw.TYPE, Draw.CODEC, (request, context) -> {
                    if (context.player() instanceof ServerPlayer player) handle(player, request);
                })
                .playToClient(Released.TYPE, Released.CODEC, (packet, context) ->
                        context.enqueueWork(() -> playback.accept(packet)));
    }

    public static void handle(ServerPlayer player, Draw request) {
        if (!request.start()) {
            if (player.getUseItem().getItem() instanceof EquipmentBow) player.stopUsingItem();
            return;
        }
        if (player.getInventory().selected == request.slot() && player.isAlive() && !player.isRemoved()
                && !player.isSpectator() && !player.isSleeping() && !player.isUsingItem()
                && !player.isAutoSpinAttack() && player.containerMenu == player.inventoryMenu
                && player.getMainHandItem().getItem() instanceof EquipmentBow bow) {
            player.resetLastActionTime();
            bow.beginDraw(player);
        }
    }
}
