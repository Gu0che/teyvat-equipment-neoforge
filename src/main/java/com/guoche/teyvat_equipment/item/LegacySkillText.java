package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Displays the migrated prose. Callers supply live values for the original placeholders. */
public final class LegacySkillText {
    private static final String SHARED = "skill.teyvat_equipment.melee.";
    private static final String DEFAULT_LANGUAGE = "/assets/teyvat_equipment/lang/en_us.json";
    private static final Pattern TOKEN = Pattern.compile("@([a-zA-Z0-9_]+)@");

    private LegacySkillText() {}

    public static void append(ItemStack stack, List<Component> lines, Map<String, String> values) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        String key = "skill.teyvat_equipment." + id + ".";
        var language = Language.getInstance();
        String normal = prose(language, key + "normal.prose");
        var definition = SkillWeapon.definition(stack);
        var timing = definition.timing();
        var family = definition.animationFamily();
        if (family == WeaponAnimationFamily.BOW) {
            lines.add(Component.translatable(SHARED + "normal.bow").withStyle(ChatFormatting.GRAY));
        } else if (family == WeaponAnimationFamily.CATALYST && normal == null) {
            lines.add(Component.translatable(SHARED + "normal.catalyst").withStyle(ChatFormatting.GRAY));
        }
        if (normal != null) {
            String title = switch (family) {
                case BOW -> "normal.title";
                case CATALYST -> "normal.catalyst_title";
                default -> "normal.melee_title";
            };
            lines.add(Component.translatable(SHARED + title, Component.translatable(key + "normal.name"))
                    .withStyle(ChatFormatting.AQUA));
            appendProse(lines, key + "normal.prose", normal, values);
        }
        lines.add(Component.translatable(SHARED + "e", Component.translatable(key + "E.name")).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(SHARED + "cooldown", WeaponText.seconds(timing.skillCooldown())).withStyle(ChatFormatting.GRAY));
        appendProse(lines, key + "E.prose", prose(language, key + "E.prose"), values);
        lines.add(Component.translatable(SHARED + "q", Component.translatable(key + "Q.name")).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(SHARED + "cost", timing.burstCost(), WeaponText.seconds(timing.burstCooldown()))
                .withStyle(ChatFormatting.GRAY));
        appendProse(lines, key + "Q.prose", prose(language, key + "Q.prose"), values);
    }

    private static String prose(Language language, String key) {
        return language.has(key) ? language.getOrDefault(key) : DefaultProse.TEXT.get(key);
    }

    private static void appendProse(List<Component> lines, String key, String prose, Map<String, String> values) {
        String rendered = TOKEN.matcher(Objects.requireNonNull(prose, key)).replaceAll(match ->
                java.util.regex.Matcher.quoteReplacement(Objects.requireNonNull(values.get(match.group(1)),
                        key + ": missing tooltip value " + match.group(1))));
        for (String paragraph : rendered.replace("**", "").split("\n")) {
            int start = 0;
            int width = 0;
            int lastSpace = -1;
            for (int i = 0; i < paragraph.length(); i++) {
                char character = paragraph.charAt(i);
                int units = character > 255 ? 2 : 1;
                if (Character.isWhitespace(character)) lastSpace = i;
                if (width + units > 66) {
                    int end = lastSpace > start ? lastSpace : i;
                    line(lines, paragraph.substring(start, end));
                    start = end == lastSpace ? end + 1 : end;
                    i = start - 1;
                    width = 0;
                    lastSpace = -1;
                    continue;
                }
                width += units;
            }
            if (start < paragraph.length()) line(lines, paragraph.substring(start));
        }
    }

    private static void line(List<Component> lines, String text) {
        lines.add(Component.translatable(SHARED + "line", text).withStyle(ChatFormatting.GRAY));
    }

    // Dedicated servers do not load client resource-pack translations.
    private static final class DefaultProse {
        private static final Map<String, String> TEXT = load();

        private static Map<String, String> load() {
            try (var stream = Objects.requireNonNull(LegacySkillText.class.getResourceAsStream(DEFAULT_LANGUAGE),
                    DEFAULT_LANGUAGE)) {
                Map<String, String> prose = new HashMap<>();
                Language.loadFromJson(stream, (key, text) -> {
                    if (key.endsWith(".prose")) prose.put(key, text);
                });
                return Map.copyOf(prose);
            } catch (IOException failure) {
                throw new IllegalStateException("Could not load " + DEFAULT_LANGUAGE, failure);
            }
        }
    }
}
