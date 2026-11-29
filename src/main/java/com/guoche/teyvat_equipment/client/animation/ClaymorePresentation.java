package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.runtime.ClaymoreUse;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class ClaymorePresentation {
    private static final Vec3 THIRD_GRIP = new Vec3(.28, -.35, -.45);
    private static final Vec3 FIRST_GRIP = new Vec3(.85, -.55, -1);
    private static final float AXIS_COMPONENT = (float) Math.sqrt(.5);
    private static final float FIRST_PERSON_BLADE_DEPTH = .5F;

    static final class State {
        final ClaymorePose.Motion motion = new ClaymorePose.Motion();
        Item item;
        int slot;
        boolean swinging;
        int swingTime;
        long skillUntil;
        Item skillItem;
    }

    private record Rig(Player player, Matrix4f weapon, float leftScale, float rightScale) {}

    private static final Map<PlayerModel<?>, Rig> RIGS = new WeakHashMap<>();

    private ClaymorePresentation() {}

    public static boolean canPose(Minecraft client, Player player) {
        return !com.guoche.teyvat_equipment.combat.runtime.CombatRuntime.usesCustomMelee(player.getMainHandItem())
                && player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isSleeping()
                && !player.isUsingItem() && !player.isFallFlying() && !player.isVisuallySwimming()
                && !player.isAutoSpinAttack() && (player != client.player
                || client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && !client.options.keyUse.isDown());
    }

    static void tick(State state, Minecraft client, Player player,
                     WeaponAnimationFamily family, int slot, long now) {
        Item item = player.getMainHandItem().getItem();
        if (state.item != item || state.slot != slot) {
            state.motion.cancel();
            state.item = item;
            state.slot = slot;
        }
        boolean swinging = player.swinging && player.swingingArm == InteractionHand.MAIN_HAND;
        boolean strike = swinging && (!state.swinging || player.swingTime < state.swingTime);
        state.swinging = swinging;
        state.swingTime = player.swingTime;
        if (family != WeaponAnimationFamily.CLAYMORE || !canPose(client, player)
                || skillOwns(state, player, now) || BetterCombatPose.handlesWeapon(player) || BetterCombatPose.ownsPose(player)) {
            state.motion.cancel();
        } else if (strike) {
            // Native melee checks charge at the half-tick sample.
            int recharge = Math.max(1, (int) Math.ceil(player.getCurrentItemAttackStrengthDelay() - .5F));
            state.motion.strike(now, recharge);
        }
    }

    public static void skillPose(int entityId, boolean burst) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof Player player) || !ClaymoreUse.holds(player)) return;
        var state = PlayerAnimationStore.of(player).claymore;
        state.motion.cancel();
        state.skillItem = player.getMainHandItem().getItem();
        state.skillUntil = level.getGameTime() + (burst ? 20 : 6);
        player.swing(InteractionHand.MAIN_HAND, false);
    }

    private static boolean skillOwns(State state, Player player, long now) {
        return state.skillItem == player.getMainHandItem().getItem() && now < state.skillUntil;
    }

    public static boolean readyForRepeat(Player player) {
        var animations = PlayerAnimationStore.get(player);
        long now = player.level().getGameTime();
        return !ClaymoreUse.holds(player) || animations == null
                || !skillOwns(animations.claymore, player, now) && animations.claymore.motion.ready(now);
    }

    private static @Nullable ClaymorePose.Pose frame(Player player, float partial) {
        var client = Minecraft.getInstance();
        if (!ClaymoreUse.holds(player) || !canPose(client, player)) return null;
        float draw = WeaponEquipAnimation.progress(player, player.getMainArm(), player.getMainHandItem(),
                WeaponAnimationFamily.CLAYMORE, partial);
        if (BetterCombatPose.handlesWeapon(player)) {
            return draw < 0 ? null : ClaymorePose.draw(draw);
        }
        if (BetterCombatPose.ownsPose(player)) return null;
        var animations = PlayerAnimationStore.get(player);
        long now = player.level().getGameTime();
        if (animations != null && skillOwns(animations.claymore, player, now)) return null;
        if (animations != null && animations.claymore.item == player.getMainHandItem().getItem()
                && (player != client.player || animations.claymore.slot == player.getInventory().selected)
                && animations.claymore.motion.active(now)) {
            return animations.claymore.motion.frame(now, partial);
        }
        return ClaymorePose.draw(draw);
    }

    public static boolean presenting(Player player, float partial) {
        return frame(player, partial) != null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void firstPerson(RenderHandEvent event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || !ClaymoreUse.holds(player)) return;
        if (event.getHand() == InteractionHand.OFF_HAND) {
            event.setCanceled(true);
            return;
        }
        if (player.isScoping() || !player.getMainHandItem().is(event.getItemStack().getItem())) return;
        var motion = frame(player, event.getPartialTick());
        if (motion == null) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            weapon(pose, motion.forView(true), true, player.getMainArm() == HumanoidArm.LEFT);
            client.gameRenderer.itemInHandRenderer.renderItem(player, event.getItemStack(), ItemDisplayContext.NONE, false,
                    pose, event.getMultiBufferSource(), event.getPackedLight());
        } finally {
            pose.popPose();
        }
        event.setCanceled(true);
    }

    static void poseThirdPerson(PlayerModel<?> model, Player player, float partial) {
        restoreArms(model);
        var frame = frame(player, partial);
        if (frame == null) return;
        var motion = frame.forView(false);
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        var target = new PoseStack();
        target.translate(model.body.x / 16F, model.body.y / 16F, model.body.z / 16F);
        target.mulPose(Axis.ZP.rotationDegrees(180));
        weapon(target, motion, false, left);
        RIGS.put(model, new Rig(player, target.last().pose(), model.leftArm.yScale, model.rightArm.yScale));

        double bodyY = model.body.y / 16.0;
        aim(model.rightArm, hand(motion, left ? -.1 : .075, left), bodyY);
        aim(model.leftArm, hand(motion, left ? .075 : -.1, left), bodyY);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    @SubscribeEvent
    public static void afterPlayerRender(RenderPlayerEvent.Post event) {
        restoreArms(event.getRenderer().getModel());
    }

    private static void restoreArms(PlayerModel<?> model) {
        var rig = RIGS.remove(model);
        if (rig == null) return;
        model.leftArm.yScale = model.leftSleeve.yScale = rig.leftScale;
        model.rightArm.yScale = model.rightSleeve.yScale = rig.rightScale;
    }

    public static boolean applyBetterCombatDraw(PoseStack pose, PlayerModel<?> model, Player player) {
        var rig = RIGS.get(model);
        if (rig == null || rig.player != player || !BetterCombatPose.handlesWeapon(player)) return false;
        HeldItemTransform.multiply(pose, rig.weapon);
        return true;
    }

    public static boolean applyThirdPerson(PoseStack pose, PlayerModel<?> model, Player player, boolean left) {
        var rig = RIGS.get(model);
        if (rig == null || rig.player != player) return false;
        HeldItemTransform.multiply(pose, HeldItemTransform.handMatrix(model, player, left).invert().mul(rig.weapon));
        return true;
    }

    private static Vec3 hand(ClaymorePose.Pose motion, double alongHilt, boolean left) {
        // The 45-degree roll brings the sprite's diagonal hilt axis to vertical before pitching it.
        double pitch = Math.toRadians(motion.pitch());
        Vec3 at = THIRD_GRIP.add(motion.offset()).add(0, alongHilt * Math.cos(pitch), alongHilt * Math.sin(pitch));
        return left ? new Vec3(-at.x, at.y, at.z) : at;
    }

    private static void aim(ModelPart arm, Vec3 grip, double bodyY) {
        Vec3 target = new Vec3(-grip.x, -grip.y + bodyY, grip.z);
        Vec3 delta = target.subtract(arm.x / 16.0, arm.y / 16.0, arm.z / 16.0);
        arm.xRot = (float) Math.atan2(delta.z, Math.hypot(delta.x, delta.y));
        arm.yRot = 0;
        arm.zRot = (float) Math.atan2(-delta.x, delta.y);
        arm.yScale = (float) (delta.length() / .625);
    }

    private static void weapon(PoseStack pose, ClaymorePose.Pose motion, boolean first, boolean left) {
        if (left) pose.scale(-1, 1, 1);
        Vec3 at = (first ? FIRST_GRIP : THIRD_GRIP).add(motion.offset()).add(0, motion.lift(), 0);
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.XP.rotationDegrees(motion.pitch()));
        pose.mulPose(Axis.ZP.rotationDegrees(45));
        pose.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(motion.bank()), AXIS_COMPONENT, AXIS_COMPONENT, 0));
        float size = first ? 1.15F : 1.45F;
        // Scale the generated item's depth in model space, even when the blade rolls during a swing.
        pose.scale(size, size, first ? size * FIRST_PERSON_BLADE_DEPTH : size);
        pose.translate(.28125, .28125, 0);
    }
}
