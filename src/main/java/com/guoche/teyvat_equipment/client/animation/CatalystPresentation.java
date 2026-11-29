package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.client.render.SpellbookRenderer;
import com.guoche.teyvat_equipment.item.EquipmentCatalyst;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.network.CatalystNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;

public final class CatalystPresentation {
    static final IClientItemExtensions BOOK = new IClientItemExtensions() {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return SpellbookRenderer.get();
        }

        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                                               ItemStack stack, float partial, float equip, float swing) {
            if (arm != player.getMainArm() || !player.getMainHandItem().is(stack.getItem())) return false;
            var frame = recoil(player, partial);
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            pose.translate(side * (.56F + frame.x()), -.52F - equip * .6F + frame.y(), -.72F + frame.back());
            pose.mulPose(Axis.XP.rotationDegrees(frame.pitch()));
            pose.mulPose(Axis.ZP.rotationDegrees(side * frame.roll()));
            return true;
        }
    };

    static final class State {
        final SpellbookMotion book = new SpellbookMotion();
        Item item;
        int slot;
        final CatalystMotion motion = new CatalystMotion();

        void select(Item selected, int selectedSlot) {
            if (item == selected && slot == selectedSlot) return;
            item = selected;
            slot = selectedSlot;
            book.reset();
            motion.reset();
        }
    }

    private CatalystPresentation() {}

    public static void receivePose(CatalystNetwork.Pose packet) {
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null || !(level.getEntity(packet.entityId()) instanceof Player player)
                || !player.getMainHandItem().is(packet.weapon())) return;
        int slot = player == client.player ? player.getInventory().selected : -1;
        if (slot >= 0 && slot != packet.slot()) return;
        var state = PlayerAnimationStore.of(player).catalyst;
        state.select(packet.weapon(), slot);
        state.motion.accept(packet.phase(), packet.chargeTicks(), level.getGameTime());
    }

    static void tick(State state, Player player, ItemStack selected, int slot, long now, boolean handRaised) {
        Item item = selected.getItem();
        state.select(item, slot);
        if (!(item instanceof EquipmentCatalyst) || !player.isAlive() || player.isSpectator()) return;
        state.motion.tick(now);
        state.book.tick(handRaised, state.motion.charging() && !state.motion.recoiling(now),
                state.motion.releaseProgress(now), state.motion.channeling(now));
    }

    public static float tomeChargeProgress(Player player, float partial) {
        var state = selectedState(player);
        return state == null || !BuiltInRegistries.ITEM.getKey(state.item).equals(WeaponDefinitions.TOME)
                ? -1 : state.motion.chargeProgress(player.level().getGameTime(), partial);
    }

    private static State selectedState(Player player) {
        var animations = PlayerAnimationStore.get(player);
        if (animations == null) return null;
        var state = animations.catalyst;
        if (state.item != player.getMainHandItem().getItem()
                || player == Minecraft.getInstance().player && state.slot != player.getInventory().selected) return null;
        return state;
    }

    private static CatalystMotion.Frame recoil(Player player, float partial) {
        var state = selectedState(player);
        return state == null ? CatalystMotion.Frame.REST : state.motion.frame(player.level().getGameTime(), partial);
    }

    public static SpellbookMotion.Frame book(LivingEntity holder, ItemStack stack, float partial) {
        if (holder instanceof Player player && holder.getMainHandItem() == stack) {
            var state = selectedState(player);
            return state == null ? new SpellbookMotion.Frame(0, 0) : state.book.frame(partial);
        }
        return new SpellbookMotion.Frame(.78F, 0);
    }

    public static float ringRotation(LivingEntity holder, ItemStack stack, float partial) {
        if (!(holder instanceof Player player) || holder.getMainHandItem() != stack) return 0;
        var state = selectedState(player);
        return state == null ? 0 : state.book.rotation(partial);
    }

    public static void uprightMoonglow(PoseStack pose, PlayerModel<?> model, HumanoidArm arm, ItemStack stack) {
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(WeaponDefinitions.MOONGLOW)) return;
        var hand = HeldItemTransform.handMatrix(model, arm, arm == HumanoidArm.LEFT);
        // Keep the animated hand position, but remove the arm's rotation from the ring's display basis.
        var upright = new Matrix4f().translation(hand.m30(), hand.m31(), hand.m32())
                .rotate(Axis.XP.rotationDegrees(-90)).rotate(Axis.YP.rotationDegrees(180));
        HeldItemTransform.multiply(pose, hand.invert().mul(upright));
    }

    public static boolean ownsSwing(Player player) {
        return player.getMainHandItem().getItem() instanceof EquipmentCatalyst
                && player.swingingArm == InteractionHand.MAIN_HAND;
    }

    static void poseThirdPerson(PlayerModel<?> model, Player player, float partial) {
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND
                || player.swinging && player.swingingArm == InteractionHand.OFF_HAND) return;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        var arm = left ? model.leftArm : model.rightArm;
        var frame = recoil(player, partial);
        arm.xRot -= .40F - frame.back() * 1.5F;
        arm.zRot += (left ? -1 : 1) * (float) Math.toRadians(frame.roll());
        (left ? model.leftSleeve : model.rightSleeve).copyFrom(arm);
    }
}
