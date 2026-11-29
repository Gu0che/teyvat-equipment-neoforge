package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.client.model.TranscendenceModels;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.raiden.RaidenAbility;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class WeaponEquipAnimation {
    private static final IClientItemExtensions FIRST_PERSON = new IClientItemExtensions() {
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                                               ItemStack stack, float partial, float equip, float swing) {
            var family = family(stack, player.level().getGameTime());
            if (family == WeaponAnimationFamily.BOW) {
                return BowPresentation.firstPerson(pose, player, arm, stack, partial, equip,
                        progress(player, arm, stack, family, partial));
            }
            if (family == WeaponAnimationFamily.SWORD && arm == player.getMainArm()) {
                return SwordPresentation.firstPerson(pose, player, stack, partial, equip);
            }
            boolean left = arm == HumanoidArm.LEFT;
            boolean mainPolearm = family == WeaponAnimationFamily.POLEARM && arm == player.getMainArm()
                    && player.getMainHandItem().is(stack.getItem());
            if (mainPolearm && PolearmPresentation.firstPerson(pose, player, partial, equip, left)) {
                return true;
            }
            boolean slashHold = mainPolearm && PolearmPresentation.usesFirstPersonSlashHold(player, stack);
            float progress = progress(player, arm, stack, family, partial);
            if (progress < 0 || swing > .001F) {
                if (!slashHold) return false;
                PolearmPresentation.firstPersonHold(pose, left, equip, PolearmPose.FIRST_PERSON_SLASH_IDLE_LIFT);
                return true;
            }
            float lift = slashHold ? PolearmPose.FIRST_PERSON_SLASH_IDLE_LIFT * progress : 0;
            PolearmPresentation.firstPersonHold(pose, left, 0, lift);
            PolearmPresentation.draw(pose, progress, left, true);
            return true;
        }
    };

    private WeaponEquipAnimation() {
    }

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof SkillWeapon weapon && weapon.definition().animationFamily() != WeaponAnimationFamily.NONE) {
                if (WeaponDefinitions.TRANSCENDENCE.equals(weapon.definition().ability())) {
                    event.registerItem(TranscendenceModels.ITEM, item);
                } else {
                    event.registerItem(weapon.definition().animationFamily() == WeaponAnimationFamily.CATALYST
                            ? CatalystPresentation.BOOK : FIRST_PERSON, item);
                }
            }
        }
    }

    public static void skipCurrentSelection(LocalPlayer player) {
        var animations = PlayerAnimationStore.of(player);
        animations.sword.motion.cancel();
        BowPresentation.cancel(player);
        animations.polearm.motion.cancel();
        animations.claymore.motion.cancel();
        animations.equip
                .skip(player.getMainHandItem().getItem(), player.getInventory().selected);
    }

    public static void poseThirdPersonEquip(net.minecraft.client.model.PlayerModel<?> model, Player player, float partial) {
        var stack = player.getMainHandItem();
        var family = family(stack, player.level().getGameTime());
        if (family == WeaponAnimationFamily.BOW) {
            BowPresentation.thirdPersonArms(model, player, partial, progress(player, player.getMainArm(), stack, family, partial));
            return;
        }
        if (family == WeaponAnimationFamily.CATALYST) {
            CatalystPresentation.poseThirdPerson(model, player, partial);
            return;
        }
        if (family == WeaponAnimationFamily.CLAYMORE) {
            ClaymorePresentation.poseThirdPerson(model, player, partial);
            return;
        }
        if (family != WeaponAnimationFamily.POLEARM || BetterCombatPose.ownsPose(player)) return;
        PolearmPresentation.finalizeSlashArm(model, player, partial);
        var arm = player.getMainArm();
        float draw = progress(player, arm, stack, WeaponAnimationFamily.POLEARM, partial);
        if (draw < 0) return;
        boolean left = arm == HumanoidArm.LEFT;
        var part = left ? model.leftArm : model.rightArm;
        part.xRot -= .35F * (1 - draw * draw * (3 - 2 * draw));
        (left ? model.leftSleeve : model.rightSleeve).copyFrom(part);
    }

    public static float polearmHandHeightInput(float attackStrength) {
        var player = Minecraft.getInstance().player;
        if (player != null && family(player.getMainHandItem(), player.level().getGameTime()) == WeaponAnimationFamily.POLEARM
                && !BetterCombatPose.handlesWeapon(player)) {
            return 1;
        }
        return attackStrength;
    }

    public static void applyThirdPerson(Player player, HumanoidArm arm, ItemStack stack, PoseStack pose) {
        var family = family(stack, player.level().getGameTime());
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        if (family == WeaponAnimationFamily.BOW && arm == player.getMainArm()
                && player.getMainHandItem().is(stack.getItem())) {
            BowPresentation.thirdPersonItem(pose, player, stack, arm == HumanoidArm.LEFT, partial,
                    progress(player, arm, stack, family, partial));
            return;
        }
        if (family == WeaponAnimationFamily.POLEARM && arm == player.getMainArm()
                && player.getMainHandItem().is(stack.getItem())
                && PolearmPresentation.thirdPersonItem(pose, player, partial, arm == HumanoidArm.LEFT)) {
            return;
        }
        float progress = progress(player, arm, stack, family, partial);
        if (progress < 0) {
            return;
        }
        if (family == WeaponAnimationFamily.POLEARM) {
            PolearmPresentation.draw(pose, progress, arm == HumanoidArm.LEFT, false);
        }
    }

    static float progress(Player player, HumanoidArm arm, ItemStack stack, WeaponAnimationFamily family,
                                  float partial) {
        var animations = PlayerAnimationStore.get(player);
        var motion = animations == null ? null : animations.equip;
        if (motion == null || family == WeaponAnimationFamily.NONE || arm != player.getMainArm()
                || !player.getMainHandItem().is(stack.getItem())) {
            return -1;
        }
        var client = Minecraft.getInstance();
        int slot = player == client.player ? player.getInventory().selected : -1;
        return interrupted(client, player) ? -1
                : motion.progress(stack.getItem(), slot, family, player.level().getGameTime(), partial);
    }

    static boolean interrupted(Minecraft client, Player player) {
        var family = family(player.getMainHandItem(), player.level().getGameTime());
        return !player.isAlive() || player.isRemoved() || player.isSpectator() || player.isSleeping()
                || player.isUsingItem() || player.isAutoSpinAttack() || player.swinging
                || (family == WeaponAnimationFamily.BOW && BowPresentation.recovering(player))
                || (family == WeaponAnimationFamily.CLAYMORE && !ClaymorePresentation.canPose(client, player))
                || (player == client.player && (client.screen != null || client.options.keyAttack.isDown()
                        || client.options.keyUse.isDown()))
                || (family == WeaponAnimationFamily.BOW ? BetterCombatPose.handlesWeapon(player)
                        : (family == WeaponAnimationFamily.POLEARM || family == WeaponAnimationFamily.CLAYMORE)
                            ? BetterCombatPose.ownsAttackPose(player)
                        : BetterCombatPose.ownsPose(player));
    }

    static WeaponAnimationFamily family(ItemStack stack, long now) {
        if (RaidenAbility.dreamsword(stack, now)) return WeaponAnimationFamily.SWORD;
        var definition = SkillWeapon.definition(stack);
        return definition == null ? WeaponAnimationFamily.NONE : definition.animationFamily();
    }

}
