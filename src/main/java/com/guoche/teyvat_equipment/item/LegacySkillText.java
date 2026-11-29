package com.guoche.teyvat_equipment.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Displays the migrated prose. Callers supply live values for the original placeholders. */
public final class LegacySkillText {
    private static final String SHARED = "skill.teyvat_equipment.melee.";
    private static final String RESOURCE = "/assets/teyvat_equipment/legacy_skill_prose.json";
    private static final Pattern TOKEN = Pattern.compile("@([a-zA-Z0-9_]+)@");
    private static final JsonObject PROSE = load();

    private LegacySkillText() {}

    public static void append(ItemStack stack, List<Component> lines, Map<String, String> values) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        String key = "skill.teyvat_equipment." + id + ".";
        JsonObject sections = PROSE.getAsJsonObject(id);
        var definition = SkillWeapon.definition(stack);
        var timing = definition.timing();
        var family = definition.animationFamily();
        if (family == WeaponAnimationFamily.BOW) {
            lines.add(Component.translatable(SHARED + "normal.bow").withStyle(ChatFormatting.GRAY));
        } else if (family == WeaponAnimationFamily.CATALYST && !sections.has("normal")) {
            lines.add(Component.translatable(SHARED + "normal.catalyst").withStyle(ChatFormatting.GRAY));
        }
        if (sections.has("normal")) {
            String title = switch (family) {
                case BOW -> "normal.title";
                case CATALYST -> "normal.catalyst_title";
                default -> "normal.melee_title";
            };
            lines.add(Component.translatable(SHARED + title, Component.translatable(key + "normal.name"))
                    .withStyle(ChatFormatting.AQUA));
            appendProse(lines, id, sections.get("normal").getAsString(), values);
        }
        lines.add(Component.translatable(SHARED + "e", Component.translatable(key + "E.name")).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(SHARED + "cooldown", WeaponText.seconds(timing.skillCooldown())).withStyle(ChatFormatting.GRAY));
        appendProse(lines, id, sections.get("E").getAsString(), values);
        lines.add(Component.translatable(SHARED + "q", Component.translatable(key + "Q.name")).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(SHARED + "cost", timing.burstCost(), WeaponText.seconds(timing.burstCooldown()))
                .withStyle(ChatFormatting.GRAY));
        appendProse(lines, id, sections.get("Q").getAsString(), values);
    }

    private static void appendProse(List<Component> lines, String id, String prose, Map<String, String> values) {
        String rendered = TOKEN.matcher(prose).replaceAll(match -> java.util.regex.Matcher.quoteReplacement(
                Objects.requireNonNull(values.get(match.group(1)), id + ": missing tooltip value " + match.group(1))));
        // Keep the old wrapping and markup handling so the original prose fits the inventory tooltip.
        for (String paragraph : rendered.replace("**", "").split("\n")) {
            int start = 0;
            int width = 0;
            for (int i = 0; i < paragraph.length(); i++) {
                int units = paragraph.charAt(i) > 255 ? 2 : 1;
                if (width + units > 66) {
                    line(lines, paragraph.substring(start, i));
                    start = i;
                    width = 0;
                }
                width += units;
            }
            if (start < paragraph.length()) line(lines, paragraph.substring(start));
        }
    }

    private static void line(List<Component> lines, String text) {
        lines.add(Component.translatable(SHARED + "line", text).withStyle(ChatFormatting.GRAY));
    }

    private static JsonObject load() {
        try (var stream = Objects.requireNonNull(LegacySkillText.class.getResourceAsStream(RESOURCE), RESOURCE);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException failure) {
            throw new IllegalStateException("Could not load " + RESOURCE, failure);
        }
    }
}
