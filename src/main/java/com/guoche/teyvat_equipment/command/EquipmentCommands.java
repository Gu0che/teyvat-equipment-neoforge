package com.guoche.teyvat_equipment.command;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class EquipmentCommands {
    private static final SimpleCommandExceptionType NOT_WEAPON = new SimpleCommandExceptionType(
            Component.translatable("commands.teyvat_equipment.not_weapon"));

    private EquipmentCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(TeyvatEquipment.MOD_ID)
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enhance")
                        .executes(context -> upgrade(context.getSource(), 1, false))
                        .then(Commands.argument("levels", IntegerArgumentType.integer(1))
                                .executes(context -> upgrade(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "levels"), false))))
                .then(Commands.literal("refine")
                        .executes(context -> upgrade(context.getSource(), 1, true))
                        .then(Commands.argument("ranks", IntegerArgumentType.integer(1))
                                .executes(context -> upgrade(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "ranks"), true))))
                .then(Commands.literal("charge").executes(context -> charge(context.getSource())))
                .then(Commands.literal("pending").executes(context -> pending(context.getSource()))));
    }

    private static int upgrade(CommandSourceStack source, int amount, boolean refinement) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        var definition = SkillWeapon.definition(held);
        if (definition == null) {
            throw NOT_WEAPON.create();
        }

        WeaponGrowth current = WeaponGrowth.read(held);
        int previous = refinement ? current.refinement() : current.enhancement();
        int limit = refinement ? definition.maxRefinement() : definition.maxEnhancement();
        int next = previous + Math.min(amount, limit - previous);
        if (next == previous) {
            source.sendFailure(Component.translatable("commands.teyvat_equipment.limit"));
            return 0;
        }

        ItemStack upgraded = refinement ? WeaponGrowth.withRefinement(held, next)
                : WeaponGrowth.withEnhancement(held, next, next == limit ? 0 : current.experience());
        player.setItemInHand(InteractionHand.MAIN_HAND, upgraded);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        WeaponFeedback.notifyUpgrade(player, WeaponFeedback.upgradeSound(held, upgraded));
        String message = refinement ? "commands.teyvat_equipment.refined" : "commands.teyvat_equipment.enhanced";
        source.sendSuccess(() -> Component.translatable(message, upgraded.getHoverName(), next), false);
        return next - previous;
    }

    private static int charge(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        var definition = SkillWeapon.definition(held);
        if (definition == null) {
            throw NOT_WEAPON.create();
        }

        var timing = definition.timing();
        if (timing == null) {
            source.sendFailure(Component.translatable("commands.teyvat_equipment.no_energy"));
            return 0;
        }
        int capacity = timing.capacity();
        WeaponFeedback.charge(player, held, capacity);
        player.containerMenu.broadcastChanges();
        source.sendSuccess(() -> Component.translatable("commands.teyvat_equipment.charged",
                held.getHoverName(), capacity), false);
        return 1;
    }

    private static int pending(CommandSourceStack source) {
        var tasks = CombatRuntime.pending(source.getLevel());
        if (tasks.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No scheduled effects in this dimension"), false);
        }
        for (ScheduledEffect task : tasks) {
            source.sendSuccess(() -> Component.literal(task.ability() + " | " + task.owner()
                    + " | due tick " + task.dueAt()), false);
        }
        return tasks.size();
    }
}
