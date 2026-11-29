package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class PolearmPresentation {
    private static final TagKey<Item> SLASHING_POLEARMS = TagKey.create(Registries.ITEM, TeyvatEquipment.id("slashing_polearms"));
    private PolearmPresentation() {}

    static final class State {
        final PolearmMotion motion = new PolearmMotion();
        Item item;
        int slot;
        boolean swinging;
        boolean pendingSkillStrike;
        boolean skillStrike;
        int swingTime;
        boolean eligible;
    }

    private static void bind(State state, Item item, int slot) {
        if (state.item != item || state.slot != slot) {
            state.motion.cancel();
            state.pendingSkillStrike = false;
            state.skillStrike = false;
            state.item = item;
            state.slot = slot;
        }
    }

    static void queueSkillStrike(Player player) {
        var client = Minecraft.getInstance();
        var animations = PlayerAnimationStore.of(player);
        int slot = player == client.player ? player.getInventory().selected : -1;
        Item item = player.getMainHandItem().getItem();
        bind(animations.polearm, item, slot);
        animations.polearm.pendingSkillStrike = true;
        animations.equip.skip(item, slot);
    }

    static void tick(State state, Minecraft client, Player player, boolean polearm, int slot, long now) {
        boolean local = player == client.player;
        bind(state, player.getMainHandItem().getItem(), slot);
        boolean swinging = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND;
        boolean strike = swinging && (!state.swinging || player.swingTime < state.swingTime);
        boolean skill = state.pendingSkillStrike || (state.skillStrike && state.motion.frame(now, 0).active());
        boolean canAnimate = polearm && player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !player.isUsingItem() && !player.isAutoSpinAttack() && (!local || client.screen == null);
        state.eligible = canAnimate && (skill || !BetterCombatPose.handlesWeapon(player)
                && !(player.swinging && player.swingingArm == InteractionHand.OFF_HAND)
                && (!local || !client.options.keyUse.isDown()) && !BetterCombatPose.ownsPose(player));
        if (state.eligible && skill) {
            if (state.pendingSkillStrike) state.motion.skillStrike(now);
            state.skillStrike = true;
        } else {
            if (state.eligible) {
                state.motion.tick(strike, local && client.options.keyAttack.isDown(),
                        player.getMainHandItem().is(SLASHING_POLEARMS), now);
            } else {
                state.motion.cancel();
            }
            state.skillStrike = false;
        }
        state.pendingSkillStrike = false;
        state.swinging = swinging;
        state.swingTime = player.swingTime;
    }

    private static PolearmMotion.Frame frame(Player player, float partial) {
        var state = PlayerAnimationStore.get(player);
        if (state == null || !state.polearm.eligible || state.polearm.item != player.getMainHandItem().getItem()
                || (!state.polearm.skillStrike && BetterCombatPose.ownsPose(player))) {
            return null;
        }
        var frame = state.polearm.motion.frame(player.level().getGameTime(), partial);
        return frame.active() ? frame : null;
    }

    static boolean firstPerson(PoseStack pose, Player player, float partial, float equip, boolean left) {
        var frame = frame(player, partial);
        if (frame == null) return false;
        int side = left ? -1 : 1;
        if (frame.slashCombo() >= 0) {
            firstPersonHold(pose, left, equip, PolearmPose.firstPersonSlashHoldLift(frame));
            PolearmSlashPose.apply(pose, frame, true, left);
            return true;
        }
        var motion = PolearmPose.sample(frame);
        pose.translate(side * (.56F + motion.firstX()), -.52F - equip * .6F + motion.firstY(),
                -.72F + motion.firstZ());
        pose.mulPose(Axis.XP.rotationDegrees(motion.firstPitch()));
        pose.translate(0, 0, motion.firstLocalZ());
        shaftMotion(pose, motion, true, left);
        return true;
    }

    static boolean usesFirstPersonSlashHold(Player player, ItemStack stack) {
        var state = PlayerAnimationStore.get(player);
        return stack.is(SLASHING_POLEARMS) && state != null && state.polearm.item == stack.getItem()
                && state.polearm.eligible && !BetterCombatPose.handlesWeapon(player) && !BetterCombatPose.ownsPose(player);
    }

    static void firstPersonHold(PoseStack pose, boolean left, float equip, float lift) {
        pose.translate((left ? -1 : 1) * .56F, -.52F - equip * .6F + lift, -.72F);
    }

    public static boolean thirdPersonArm(PlayerModel<?> model, Player player, float partial) {
        var frame = frame(player, partial);
        if (frame == null) return false;
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        var arm = left ? model.leftArm : model.rightArm;
        if (frame.slashCombo() >= 0) {
            var target = PolearmSlashPose.thirdPersonArm(frame, left);
            model.body.yRot = 0;
            arm.xRot = target.pitch();
            arm.yRot = target.yaw();
            arm.zRot = target.roll();
            return true;
        }
        float thrust = Math.min(frame.attackAge()
                / (frame.repeated() ? PolearmPose.REPEAT_THRUST_TICKS : PolearmPose.FIRST_THRUST_TICKS), 1);
        model.body.yRot = (left ? 1 : -1) * Mth.sin(thrust * (float) Math.PI) * .12F;
        model.rightArm.z = Mth.sin(model.body.yRot) * 5;
        model.rightArm.x = -Mth.cos(model.body.yRot) * 5;
        model.leftArm.z = -model.rightArm.z;
        model.leftArm.x = -model.rightArm.x;
        arm.xRot += (float) Math.toRadians(PolearmPose.sample(frame).armPitch());
        return true;
    }

    static void finalizeSlashArm(PlayerModel<?> model, Player player, float partial) {
        var frame = frame(player, partial);
        if (frame == null || frame.slashCombo() < 0) return;
        thirdPersonArm(model, player, partial);
        if (player.getMainArm() == HumanoidArm.LEFT) model.leftSleeve.copyFrom(model.leftArm);
        else model.rightSleeve.copyFrom(model.rightArm);
    }

    static boolean thirdPersonItem(PoseStack pose, Player player, float partial, boolean left) {
        var frame = frame(player, partial);
        if (frame == null) return false;
        if (frame.slashCombo() >= 0) {
            PolearmSlashPose.apply(pose, frame, false, left);
            return true;
        }
        var motion = PolearmPose.sample(frame);
        pose.translate(0, -.125F, .125F);
        pose.mulPose(Axis.XP.rotationDegrees(motion.itemPitch()));
        pose.translate(0, .125F + motion.itemForward(), -.125F);
        shaftMotion(pose, motion, false, left);
        return true;
    }

    private static void shaftMotion(PoseStack pose, PolearmPose.Pose motion, boolean first, boolean left) {
        var axis = PolearmPose.shaftAxis(first).scale(motion.axialOffset());
        var grip = PolearmPose.gripPivot(first, left);
        pose.translate(axis.x + grip.x, axis.y + grip.y, axis.z + grip.z);
        pose.mulPose(PolearmPose.verticalTwirl(motion.spin()));
        pose.translate(-grip.x, -grip.y, -grip.z);
    }

    private static float smoothRise(float progress) {
        return progress * progress * (3 - 2 * progress);
    }

    static void draw(PoseStack pose, float progress, boolean left, boolean first) {
        float rise = smoothRise(progress);
        var grip = PolearmPose.gripPivot(first, left);
        if (!first) {
            pose.translate(0, -.18 * (1 - rise), 0);
        }
        pose.translate(grip.x, grip.y, grip.z);
        pose.mulPose(Axis.XP.rotationDegrees(360 * rise));
        pose.translate(-grip.x, -grip.y, -grip.z);
    }
}
