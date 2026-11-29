package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.client.input.BowDrawInput;
import com.guoche.teyvat_equipment.combat.amos.AmosAbility;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.item.EquipmentBow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BowPresentation {
    private BowPresentation() {
    }

    public static boolean drawing(Player player) {
        return player.isUsingItem() && BowDrawInput.isDrawing(player);
    }

    public static float pull(ItemStack stack, LivingEntity entity) {
        return entity instanceof Player player && drawing(player) && entity.getUseItem() == stack
                ? Math.min(1, (float) entity.getTicksUsingItem() / BowItem.MAX_DRAW_DURATION) : 0;
    }

    public static float specialCharge(ItemStack stack, LivingEntity entity) {
        return entity instanceof Player player && drawing(player) && entity.getUseItem() == stack
                && CombatRuntime.ability(stack) instanceof AmosAbility amos
                && entity.getTicksUsingItem() >= amos.chargeTicks() ? 1 : 0;
    }

    public static void released(int entityId, int slot, Item weapon) {
        var client = Minecraft.getInstance();
        if (client.level == null || !(client.level.getEntity(entityId) instanceof Player player)
                || !eligible(client, player, slot, weapon)) return;
        var recovery = PlayerAnimationStore.of(player).bow;
        recovery.cancel();
        // Match the legacy clock: consume the confirmation after the client tick
        // so rendering cannot count a partial tick from before the packet arrived.
        if (!player.isUsingItem() || player != client.player) {
            recovery.queue(slot, weapon, player.level().getGameTime());
        }
    }

    public static void cancel(Player player) {
        var animations = PlayerAnimationStore.get(player);
        if (animations != null) animations.bow.cancel();
    }

    static void tick(Minecraft client, Player player, BowRecoveryMotion recovery) {
        if (!recovery.idle()) {
            recovery.tick(player.level().getGameTime(), eligible(client, player, recovery.slot(), recovery.weapon()), player.isUsingItem());
        }
    }

    static boolean recovering(Player player) {
        return recovery(player, 0) != null;
    }

    private static boolean eligible(Minecraft client, Player player, int slot, Item weapon) {
        return weapon instanceof EquipmentBow && player.getMainHandItem().is(weapon) && player.isAlive() && !player.isRemoved()
                && !player.isSpectator() && !player.isSleeping() && !player.isAutoSpinAttack()
                && !BetterCombatPose.handlesWeapon(player)
                && (player != client.player || player.getInventory().selected == slot
                && client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && !client.options.keyAttack.isDown() && !client.options.keyUse.isDown());
    }

    private static BowRecoveryMotion.Frame recovery(Player player, float partial) {
        var animations = PlayerAnimationStore.get(player);
        if (animations == null || player.isUsingItem()) return null;
        var motion = animations.bow;
        var frame = motion.sample(player.level().getGameTime(), partial);
        return frame != null && eligible(Minecraft.getInstance(), player, motion.slot(), motion.weapon()) ? frame : null;
    }

    static boolean firstPerson(PoseStack pose, Player player, HumanoidArm arm, ItemStack stack, float partial,
                               float equip, float draw) {
        if (arm != player.getMainArm() || !player.getMainHandItem().is(stack.getItem())
                || drawing(player) || BetterCombatPose.handlesWeapon(player)) return false;
        var recovery = recovery(player, partial);
        if (recovery == null && draw < 0) return false;
        boolean left = arm == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        if (recovery == null) {
            float rise = smooth(draw);
            pose.translate(side * .56F, -.52F - .18F * (1 - rise), -.72F);
            axialMotion(pose, player, stack, left, true, 360 * rise, 0);
        } else {
            float weight = recovery.weight();
            pose.translate(side * .56F, -.52F - equip * .6F, -.72F);
            pose.translate(side * -.2785682F * weight, .18344387F * weight, .15731531F * weight);
            pose.mulPose(Axis.XP.rotationDegrees(-13.935F * weight));
            pose.mulPose(Axis.YP.rotationDegrees(side * 35.3F * weight));
            pose.mulPose(Axis.ZP.rotationDegrees(side * -9.785F * weight));
            pose.translate(0, 0, .04F * weight);
            pose.scale(1, 1, 1 + .2F * weight);
            pose.mulPose(Axis.YN.rotationDegrees(side * 45 * weight));
            axialMotion(pose, player, stack, left, true, recovery.degrees(), recovery.forward());
        }
        return true;
    }

    static void thirdPersonArms(PlayerModel<?> model, Player player, float partial, float draw) {
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        var recovery = recovery(player, partial);
        if (recovery == null) {
            if (draw < 0) return;
            (left ? model.leftArm : model.rightArm).xRot -= .35F * (1 - smooth(draw));
        } else {
            float weight = recovery.weight();
            model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, -(float) Math.PI / 2 + model.head.xRot);
            model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, -(float) Math.PI / 2 + model.head.xRot);
            model.rightArm.yRot = Mth.lerp(weight, model.rightArm.yRot, model.head.yRot - .1F - (left ? .4F : 0));
            model.leftArm.yRot = Mth.lerp(weight, model.leftArm.yRot, model.head.yRot + .1F + (left ? 0 : .4F));
        }
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    static void thirdPersonItem(PoseStack pose, Player player, ItemStack stack, boolean left, float partial, float draw) {
        var recovery = recovery(player, partial);
        if (recovery == null && draw < 0) return;
        axialMotion(pose, player, stack, left, false, recovery == null ? 360 * smooth(draw) : recovery.degrees(),
                recovery == null ? 0 : recovery.forward());
    }

    private static void axialMotion(PoseStack pose, Player player, ItemStack stack, boolean left, boolean first,
                                    float degrees, float forward) {
        ItemDisplayContext context = first
                ? (left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                : (left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        var model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, player.getId());
        var display = new PoseStack();
        model.getTransforms().getTransform(context).apply(left, display);
        var transform = display.last().pose();
        var pivot = transform.transformPosition(new Vector3f());
        var axis = transform.transformDirection(new Vector3f(-1, 1, 0)).normalize();
        pose.translate(axis.x * forward + pivot.x, axis.y * forward + pivot.y, axis.z * forward + pivot.z);
        pose.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(degrees), axis));
        pose.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private static float smooth(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
