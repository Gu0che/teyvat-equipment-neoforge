package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.crafting.EnhancementRecipe;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Puts the optional description and skill sections around the item's common growth lines. */
public final class WeaponTooltipLayout {
    private static final String KEY = "tooltip.teyvat_equipment.";

    private WeaponTooltipLayout() {
    }

    public static void append(ItemStack stack, List<Component> lines, @Nullable String description,
                              boolean expanded, @Nullable EnhancementRecipe recipe) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null || lines.isEmpty()) return;
        if (description != null && !description.isBlank()) addDescription(lines, description, expanded);

        int enhancement = indexOf(lines, KEY + "enhancement");
        var growth = WeaponGrowth.read(stack);
        if (enhancement >= 0) {
            Component progress = null;
            if (growth.enhancement() >= definition.maxEnhancement()) {
                progress = Component.translatable(KEY + "enhancement_max").withStyle(ChatFormatting.GRAY);
            } else if (recipe != null) {
                progress = Component.translatable(KEY + "weapon_experience", growth.experience(),
                        recipe.experienceForLevel(growth.enhancement() + 1)).withStyle(ChatFormatting.GRAY);
            }
            if (progress != null && !lines.contains(progress)) lines.add(enhancement + 1, progress);
        }

        if (!expanded) return;
        var bonus = definition.attackDamageBonus();
        var inheritance = definition.switchBonus();
        var particleHeal = definition.particleHealRatios();
        var criticalHeal = definition.criticalHitHealing();
        if (bonus != null || inheritance != null || !particleHeal.isEmpty()) {
            String key = "skill." + stack.getDescriptionId().substring("item.".length());
            Component title = Component.translatable(key + ".name").withStyle(ChatFormatting.BLUE);
            if (!lines.contains(title)) {
                int progress = Math.max(indexOf(lines, KEY + "weapon_experience"), indexOf(lines, KEY + "enhancement_max"));
                int insert = Math.max(enhancement, progress) + 1;
                var text = inheritance != null
                        ? Component.translatable(key + ".description", WeaponText.number(inheritance.atRank(growth.refinement()) * 100),
                                WeaponText.seconds(inheritance.duration()), WeaponText.seconds(inheritance.cooldown()))
                        : criticalHeal != null
                            ? Component.translatable(key + ".description", WeaponText.number(100 * bonus.atRank(growth.refinement())),
                                    WeaponText.number(100 * criticalHeal.atRank(growth.refinement())),
                                    WeaponText.seconds(criticalHeal.cooldown()))
                            : Component.translatable(key + ".description", WeaponText.number(100 * (bonus != null
                                ? bonus.atRank(growth.refinement()) : particleHeal.get(growth.refinement() - 1))));
                lines.addAll(Math.max(1, insert), List.of(title, text.withStyle(ChatFormatting.GRAY)));
            }
        }

        var ability = CombatRuntime.ability(stack);
        if (ability == null) return;
        var details = new ArrayList<Component>();
        ability.appendDetails(stack, details);
        if (details.isEmpty() || lines.contains(details.getFirst())) return;
        int energy = indexOf(lines, KEY + "energy");
        lines.addAll(energy < 0 ? lines.size() : energy + 1, details);
    }

    private static void addDescription(List<Component> lines, String description, boolean expanded) {
        var paragraphs = Arrays.asList(description.split("\\\\n|\\R"));
        // Other tooltip handlers can also add the shared hold-Shift hint or description.
        lines.subList(1, lines.size()).removeIf(line ->
                (line.getContents() instanceof TranslatableContents text
                        && text.getKey().endsWith(".hold_shift_for_description"))
                || paragraphs.contains(line.getString()));
        if (!expanded) {
            lines.add(1, Component.translatable(KEY + "hold_shift_for_description").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        int insert = 1;
        for (String paragraph : paragraphs) {
            lines.add(insert++, Component.literal(paragraph).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    private static int indexOf(List<Component> lines, String key) {
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
                return index;
            }
        }
        return -1;
    }
}
