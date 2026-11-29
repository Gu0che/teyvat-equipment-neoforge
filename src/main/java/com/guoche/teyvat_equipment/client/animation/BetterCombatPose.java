package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.runtime.BetterCombatWeapons;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

public final class BetterCombatPose {
    private static boolean failed;
    private static boolean poseCheckFailed;
    private static AnimationActivity animationActivity;

    private BetterCombatPose() {
    }

    public static void skillAttack(int entityId) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof Player player)) {
            return;
        }
        var definition = SkillWeapon.definition(player.getMainHandItem());
        if (definition == null || definition.animationFamily() != WeaponAnimationFamily.POLEARM) return;
        if (!failed && handlesWeapon(player)) {
            try {
                if (Bridge.play(player)) {
                    return;
                }
            } catch (ReflectiveOperationException | LinkageError failure) {
                failed = true;
                LogUtils.getLogger().warn("Could not play Better Combat skill attack pose", failure);
            }
        }
        PolearmPresentation.queueSkillStrike(player);
    }

    private record Ownership(ClientPacketListener connection, int slot, ItemStack stack, boolean hasAttacks) {}

    private static final Map<Player, Ownership> ATTACK_OWNERSHIP = new IdentityHashMap<>();
    private static boolean attackCheckFailed;
    private static Field connectionEnabled;

    static void beginTick() {
        ATTACK_OWNERSHIP.clear();
    }

    public static boolean handlesWeapon(Player player) {
        var connection = activeConnection();
        if (connection == null) {
            ATTACK_OWNERSHIP.remove(player);
            return false;
        }
        var inventory = player.getInventory();
        var stack = player.getMainHandItem();
        var previous = ATTACK_OWNERSHIP.get(player);
        if (previous != null && previous.connection() == connection && previous.slot() == inventory.selected
                && previous.stack() == stack) {
            return previous.hasAttacks();
        }
        boolean hasAttacks = BetterCombatWeapons.hasAttacks(stack);
        ATTACK_OWNERSHIP.put(player, new Ownership(connection, inventory.selected, stack, hasAttacks));
        return hasAttacks;
    }

    public static boolean handlesPolearmStack(ItemStack stack) {
        var client = Minecraft.getInstance();
        if (client.level == null || WeaponEquipAnimation.family(stack, client.level.getGameTime()) != WeaponAnimationFamily.POLEARM) {
            return false;
        }
        return activeConnection() != null && BetterCombatWeapons.hasAttacks(stack);
    }

    private static ClientPacketListener activeConnection() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || attackCheckFailed || !ModList.get().isLoaded("bettercombat")) {
            return null;
        }
        try {
            if (connectionEnabled == null) {
                connectionEnabled = Class.forName("net.bettercombat.client.BetterCombatClientMod").getField("ENABLED");
            }
            return connectionEnabled.getBoolean(null) ? connection : null;
        } catch (ReflectiveOperationException | LinkageError failure) {
            attackCheckFailed = true;
            LogUtils.getLogger().warn("Could not check Better Combat connection state", failure);
            return null;
        }
    }

    static boolean ownsPose(Player player) {
        if (!ModList.get().isLoaded("bettercombat")) {
            return false;
        }
        if (poseCheckFailed) {
            return true;
        }
        try {
            if (animationActivity == null) {
                animationActivity = new AnimationActivity();
            }
            return animationActivity.active(player);
        } catch (ReflectiveOperationException | LinkageError failure) {
            poseCheckFailed = true;
            LogUtils.getLogger().warn("Could not check active Better Combat pose", failure);
            return true;
        }
    }

    private static boolean attackPoseCheckFailed;
    private static java.lang.reflect.Field attackLayer;
    private static java.lang.reflect.Field attackBase;
    private static Method attackIsActive;

    /** Better Combat keeps two-handed idle layers active even between attacks. */
    static boolean ownsAttackPose(Player player) {
        if (!ModList.get().isLoaded("bettercombat")) {
            return false;
        }
        if (!handlesWeapon(player) || attackPoseCheckFailed) {
            return ownsPose(player);
        }
        try {
            if (!(player instanceof net.minecraft.client.player.AbstractClientPlayer)) return false;
            if (attackLayer == null) {
                var layer = net.minecraft.client.player.AbstractClientPlayer.class.getDeclaredField("attackAnimation");
                layer.setAccessible(true);
                var base = layer.getType().getField("base");
                attackIsActive = base.getType().getMethod("isActive");
                attackBase = base;
                attackLayer = layer;
            }
            return (boolean) attackIsActive.invoke(attackBase.get(attackLayer.get(player)));
        } catch (ReflectiveOperationException | LinkageError failure) {
            attackPoseCheckFailed = true;
            LogUtils.getLogger().warn("Could not check Better Combat attack animation layer", failure);
            return ownsPose(player);
        }
    }

    private static final class AnimationActivity {
        private final Method getAnimation;
        private final Method isActive;

        AnimationActivity() throws ReflectiveOperationException {
            var animatedPlayer = Class.forName("dev.kosmx.playerAnim.impl.IAnimatedPlayer");
            getAnimation = animatedPlayer.getMethod("playerAnimator_getAnimation");
            isActive = getAnimation.getReturnType().getMethod("isActive");
        }

        boolean active(Player player) throws ReflectiveOperationException {
            if (!getAnimation.getDeclaringClass().isInstance(player)) {
                return false;
            }
            Object animation = getAnimation.invoke(player);
            return animation != null && (boolean) isActive.invoke(animation);
        }
    }

    private static final class Bridge {
        private final Method current;
        private final Method cooldown;
        private final Method attack;
        private final Method animation;
        private final Method upswing;
        private final Method offHand;
        private final Method attributes;
        private final Method twoHanded;
        private final Method animatedHand;
        private final Method play;
        private final Class<?> animatable;

        private Bridge() throws ReflectiveOperationException {
            var helper = Class.forName("net.bettercombat.logic.PlayerAttackHelper");
            var attackHand = Class.forName("net.bettercombat.api.AttackHand");
            var attackType = Class.forName("net.bettercombat.api.WeaponAttributes$Attack");
            var attributesType = Class.forName("net.bettercombat.api.WeaponAttributes");
            var handType = Class.forName("net.bettercombat.logic.AnimatedHand");
            animatable = Class.forName("net.bettercombat.client.animation.PlayerAttackAnimatable");
            current = helper.getMethod("getCurrentAttack", Player.class, int.class);
            cooldown = helper.getMethod("getAttackCooldownTicksCapped", Player.class);
            attack = attackHand.getMethod("attack");
            animation = attackType.getMethod("animation");
            upswing = attackHand.getMethod("upswingRate");
            offHand = attackHand.getMethod("isOffHand");
            attributes = attackHand.getMethod("attributes");
            twoHanded = attributesType.getMethod("isTwoHanded");
            animatedHand = handType.getMethod("from", boolean.class, boolean.class);
            play = animatable.getMethod("playAttackAnimation", String.class, handType, float.class, float.class);
        }

        private static Bridge bridge;

        static boolean play(Player player) throws ReflectiveOperationException {
            if (bridge == null) {
                bridge = new Bridge();
            }
            return bridge.playPose(player);
        }

        private boolean playPose(Player player) throws ReflectiveOperationException {
            if (!animatable.isInstance(player)) {
                return false;
            }
            Object hand = current.invoke(null, player, 0);
            if (hand != null) {
                var pose = animation.invoke(attack.invoke(hand));
                var motionHand = animatedHand.invoke(null, offHand.invoke(hand), twoHanded.invoke(attributes.invoke(hand)));
                play.invoke(player, pose, motionHand, cooldown.invoke(null, player),
                        ((Number) upswing.invoke(hand)).floatValue());
                return true;
            }
            return false;
        }
    }
}
