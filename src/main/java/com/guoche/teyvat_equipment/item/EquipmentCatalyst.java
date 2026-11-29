package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import com.guoche.teyvat_equipment.combat.catalyst.CatalystCombat;
import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponSwitchInheritance;
import com.guoche.teyvat_equipment.item.display.WeaponSlotDisplay;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class EquipmentCatalyst extends Item implements SkillWeapon {
    private final WeaponDefinition definition;

    public EquipmentCatalyst(WeaponDefinition definition) {
        super(new Properties().stacksTo(1).fireResistant().attributes(WeaponAttributes.mainHand(definition)));
        this.definition = definition;
    }

    @Override
    public WeaponDefinition definition() {
        return definition;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!definition.hasSkills() || hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.isAlive()) {
            return InteractionResultHolder.pass(stack);
        }
        boolean burst = player.isShiftKeyDown();
        if (player instanceof ServerPlayer server) {
            CatalystCombat.cancelDraw(server);
            return CombatRuntime.use(server, stack, burst)
                    ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
        }
        var display = StackDisplay.read(stack);
        long deadline = burst ? display.burstReadyAt() : display.skillReadyAt();
        return definition.timing().canCast(display.energy(), deadline, level.getGameTime(), burst)
                ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer player) {
            if (definition.hasSkills()) WeaponFeedback.inventoryTick(player, stack);
            if (definition.switchBonus() != null) WeaponSwitchInheritance.refreshDisplay(player, stack);
        }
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

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean slotChanged) {
        return slotChanged || !previous.is(next.getItem());
    }

    @Override
    public Component getName(ItemStack stack) {
        return WeaponText.name(super.getName(stack), definition);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flags) {
        var growth = WeaponGrowth.read(stack);
        lines.add(WeaponText.stars(definition));
        lines.add(WeaponText.refinement(definition, growth));
        lines.add(WeaponText.enhancement(definition, growth));
        if (definition.hasSkills()) {
            lines.add(Component.translatable("tooltip.teyvat_equipment.energy",
                    WeaponText.number(StackDisplay.read(stack).energy()), definition.timing().capacity())
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
