package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.amos.AmosAbility;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.item.display.WeaponSlotDisplay;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class EquipmentBow extends BowItem implements SkillWeapon {
    private final WeaponDefinition definition;

    public EquipmentBow(WeaponDefinition definition) {
        super(new Properties().stacksTo(1).fireResistant().attributes(WeaponAttributes.mainHand(definition)));
        this.definition = definition;
    }

    @Override
    public WeaponDefinition definition() {
        return definition;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!definition.hasSkills() || hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.isAlive() || player.isUsingItem()) {
            return InteractionResultHolder.pass(stack);
        }
        boolean burst = player.isShiftKeyDown();
        if (player instanceof ServerPlayer server) {
            return CombatRuntime.cast(server, stack, burst)
                    ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        }
        var display = StackDisplay.read(stack);
        long deadline = burst ? display.burstReadyAt() : display.skillReadyAt();
        return definition.timing().canCast(display.energy(), deadline, level.getGameTime(), burst)
                ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
    }

    public void beginDraw(Player player) {
        super.use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack ammo, ItemStack weapon) {
        if (arrow.getOwner() instanceof ServerPlayer player && player.getUseItem() == weapon) {
            double baseline = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + WeaponAttributes.damageModifier(definition);
            double growth = Math.max(0, player.getAttributeValue(Attributes.ATTACK_DAMAGE) - baseline);
            arrow.setBaseDamage(arrow.getBaseDamage() + .5 * (definition.stars() - 1) + growth);
            if (CombatRuntime.ability(weapon) instanceof AmosAbility amos) {
                amos.trackShot(player, arrow, weapon, player.getTicksUsingItem());
            }
        }
        return arrow;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (user instanceof ServerPlayer player && CombatRuntime.ability(stack) instanceof AmosAbility amos) {
            amos.chargeCue(player, getUseDuration(stack, user) - remaining);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return WeaponText.name(super.getName(stack), definition);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flags) {
        WeaponGrowth growth = WeaponGrowth.read(stack);
        lines.add(WeaponText.stars(definition));
        lines.add(WeaponText.refinement(definition, growth));
        lines.add(WeaponText.enhancement(definition, growth));
        if (definition.hasSkills()) {
            lines.add(Component.translatable("tooltip.teyvat_equipment.energy",
                    WeaponText.number(StackDisplay.read(stack).energy()), definition.timing().capacity())
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer player) WeaponFeedback.inventoryTick(player, stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return definition.hasSkills() && StackDisplay.read(stack).energy() > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        var timing = definition.timing();
        return timing == null ? 0 : (int) Math.round(13 * StackDisplay.read(stack).energy() / timing.capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        var timing = definition.timing();
        return timing == null ? super.getBarColor(stack) : WeaponSlotDisplay.energyBarColor(stack, timing.capacity());
    }
}
