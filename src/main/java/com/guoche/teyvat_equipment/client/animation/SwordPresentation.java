package com.guoche.teyvat_equipment.client.animation;

import static com.guoche.teyvat_equipment.client.animation.HeldItemTransform.handMatrix;
import static com.guoche.teyvat_equipment.client.animation.HeldItemTransform.multiply;

import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SwordPresentation {
    static final class State {
        final SwordPose.Motion motion = new SwordPose.Motion();
        boolean swinging;
        int swingTime;
        boolean bcOwnsAttack;
    }

    private record Binding(Player player, Matrix4f item) {}

    private static final Map<PlayerModel<?>, Binding> RIGS = new java.util.WeakHashMap<>();

    private SwordPresentation() {}

    static void clear() {
        RIGS.clear();
    }

    static void tick(State state, Minecraft client, Player player, WeaponAnimationFamily family, int slot, long now) {
        state.bcOwnsAttack = family == WeaponAnimationFamily.SWORD && BetterCombatPose.handlesWeapon(player);
        boolean swinging = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND;
        boolean strike = swinging && (!state.swinging || player.swingTime < state.swingTime)
                && !state.bcOwnsAttack;
        boolean eligible = family == WeaponAnimationFamily.SWORD && eligible(client, player);
        int cooldown = Math.max(1, (int) Math.ceil(20 / Math.max(.1, player.getAttributeValue(Attributes.ATTACK_SPEED))));
        state.motion.tick(player.getMainHandItem().getItem(), slot, eligible, strike, now,
                cooldown, swingTicks(player));
        state.swinging = swinging;
        state.swingTime = player.swingTime;
    }

    private static boolean eligible(Minecraft client, Player player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isSleeping()
                && !player.isUsingItem() && !player.isAutoSpinAttack() && !BetterCombatPose.ownsPose(player)
                && !(player.swinging && player.swingingArm == InteractionHand.OFF_HAND)
                && (player != client.player || (client.screen == null && !client.options.keyUse.isDown()));
    }

    private static int swingTicks(Player player) {
        if (MobEffectUtil.hasDigSpeed(player)) {
            return Math.max(1, 5 - MobEffectUtil.getDigSpeedAmplification(player));
        }
        var slow = player.getEffect(MobEffects.DIG_SLOWDOWN);
        return slow == null ? 6 : 6 + (1 + slow.getAmplifier()) * 2;
    }

    public static boolean readyForRepeat(Player player) {
        var state = PlayerAnimationStore.get(player);
        var family = WeaponEquipAnimation.family(player.getMainHandItem(), player.level().getGameTime());
        return state == null || family != WeaponAnimationFamily.SWORD
                || state.sword.motion.ready(player.level().getGameTime());
    }

    private static SwordPose.Frame frame(Player player, float partial) {
        var animations = PlayerAnimationStore.get(player);
        var state = animations == null ? null : animations.sword;
        var family = WeaponEquipAnimation.family(player.getMainHandItem(), player.level().getGameTime());
        if (state == null || family != WeaponAnimationFamily.SWORD
                || !eligible(Minecraft.getInstance(), player)) {
            return SwordPose.REST;
        }
        var frame = state.motion.frame(player.level().getGameTime(), partial);
        return frame.draw() < 0 && state.bcOwnsAttack ? SwordPose.REST : frame;
    }

    static boolean firstPerson(PoseStack pose, Player player, ItemStack stack, float partial, float equip) {
        if (!player.getMainHandItem().is(stack.getItem())) {
            return false;
        }
        var frame = frame(player, partial);
        if (frame == SwordPose.REST) {
            return false;
        }
        boolean left = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        var display = display(player, stack, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left);
        var nativeModel = new Matrix4f().translation(side * .56F, -.52F - equip * .6F * frame.nativeEquipWeight(), -.72F)
                .mul(display);
        var rig = frame.nativeSlash() ? SwordRig.nativeSlash(frame, nativeModel, display, left)
                : SwordRig.sample(frame, nativeModel, true, left);
        multiply(pose, rig.matrix().mul(display.invert()));
        return true;
    }

    public static void poseThirdPerson(PlayerModel<?> model, Player player, float partial) {
        RIGS.remove(model);
        var frame = SwordPose.thirdPerson(frame(player, partial));
        if (frame == SwordPose.REST || frame.nativeSlash()) {
            return;
        }
        boolean left = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
        var nativeModel = handMatrix(model, player, left).mul(display(player, player.getMainHandItem(),
                left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left));
        var rig = SwordRig.sample(frame, nativeModel, false, left);
        var arm = left ? model.leftArm : model.rightArm;
        var aim = SwordRig.arm(new Vector3f(rig.grip()).sub(arm.x / 16F, arm.y / 16F, arm.z / 16F));
        arm.xRot = angle(arm.xRot, aim.pitch(), frame.weight());
        arm.yRot = angle(arm.yRot, aim.yaw(), frame.weight());
        arm.zRot = angle(arm.zRot, aim.roll(), frame.weight());
        (left ? model.leftSleeve : model.rightSleeve).copyFrom(arm);
        RIGS.put(model, new Binding(player, rig.matrix()));
    }

    public static boolean applyThirdPerson(PoseStack pose, PlayerModel<?> model, Player player, boolean left) {
        var binding = RIGS.get(model);
        if (binding == null || binding.player() != player) {
            return false;
        }
        multiply(pose, handMatrix(model, player, left).invert().mul(binding.item()));
        return true;
    }

    private static Matrix4f display(Player player, ItemStack stack, ItemDisplayContext context, boolean left) {
        var model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, player.getId());
        var pose = new PoseStack();
        model.getTransforms().getTransform(context).apply(left, pose);
        return pose.last().pose();
    }

    private static float angle(float from, float to, float weight) {
        double delta = to - from;
        return from + (float) Math.atan2(Math.sin(delta), Math.cos(delta)) * weight;
    }
}
