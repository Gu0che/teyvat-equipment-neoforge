package com.guoche.teyvat_equipment.combat.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Tiers;
import org.jetbrains.annotations.Nullable;

public record WeaponDefinition(@Nullable ResourceLocation ability, int stars, int maxEnhancement, int maxRefinement,
                               @Nullable SkillTiming timing, WeaponAnimationFamily animationFamily,
                               double enhancementAttackSpeed, Tiers tier, double attackDamage, float attackSpeed,
                               @Nullable AttackDamageBonus attackDamageBonus, @Nullable WeaponSwitchBonus switchBonus,
                               List<Double> particleHealRatios, @Nullable CriticalHitHealing criticalHitHealing) {
    public static final int MAX_STORED_ENHANCEMENT = 255;
    public static final Codec<Integer> ENHANCEMENT_LEVEL_CODEC = Codec.intRange(0, MAX_STORED_ENHANCEMENT);
    private static final Codec<Tiers> TIER_CODEC = Codec.STRING.comapFlatMap(name -> {
        try {
            return DataResult.success(Tiers.valueOf(name.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException invalid) {
            return DataResult.error(() -> "Unknown vanilla tier: " + name);
        }
    }, tier -> tier.name().toLowerCase(Locale.ROOT));
    public static final Codec<WeaponDefinition> CODEC = RecordCodecBuilder.<WeaponDefinition>create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("ability").forGetter(definition -> Optional.ofNullable(definition.ability)),
            Codec.intRange(1, 5).fieldOf("stars").forGetter(WeaponDefinition::stars),
            ENHANCEMENT_LEVEL_CODEC.fieldOf("max_enhancement").forGetter(WeaponDefinition::maxEnhancement),
            Codec.intRange(1, 5).fieldOf("max_refinement").forGetter(WeaponDefinition::maxRefinement),
            SkillTiming.CODEC.optionalFieldOf("timing").forGetter(definition -> Optional.ofNullable(definition.timing)),
            WeaponAnimationFamily.CODEC.optionalFieldOf("animation_family", WeaponAnimationFamily.NONE)
                    .forGetter(WeaponDefinition::animationFamily),
            Codec.doubleRange(0, 10).optionalFieldOf("enhancement_attack_speed", .1)
                    .forGetter(WeaponDefinition::enhancementAttackSpeed),
            TIER_CODEC.fieldOf("tier").forGetter(WeaponDefinition::tier),
            Codec.doubleRange(0, 2048).fieldOf("attack_damage").forGetter(WeaponDefinition::attackDamage),
            Codec.floatRange(.01F, 1024).fieldOf("attack_speed").forGetter(WeaponDefinition::attackSpeed),
            AttackDamageBonus.CODEC.optionalFieldOf("attack_damage_bonus")
                    .forGetter(definition -> Optional.ofNullable(definition.attackDamageBonus)),
            WeaponSwitchBonus.CODEC.optionalFieldOf("weapon_switch_bonus")
                    .forGetter(definition -> Optional.ofNullable(definition.switchBonus)),
            Codec.doubleRange(0, 1).listOf(1, 5).optionalFieldOf("particle_heal_ratios", List.of())
                    .forGetter(WeaponDefinition::particleHealRatios),
            CriticalHitHealing.CODEC.optionalFieldOf("critical_hit_healing")
                    .forGetter(definition -> Optional.ofNullable(definition.criticalHitHealing))
    ).apply(instance, (ability, stars, enhancement, refinement, timing, family, speedGrowth, tier, damage, speed, bonus, switchBonus, particleHeal, criticalHeal) ->
            new WeaponDefinition(ability.orElse(null), stars, enhancement, refinement, timing.orElse(null), family,
                    speedGrowth, tier, damage, speed, bonus.orElse(null), switchBonus.orElse(null), List.copyOf(particleHeal), criticalHeal.orElse(null))))
            .validate(definition -> {
                if ((definition.ability == null) != (definition.timing == null)) {
                    return DataResult.error(() -> "ability and timing must be set together");
                }
                var bonus = definition.attackDamageBonus;
                if (bonus != null && (!(definition.animationFamily.melee() || definition.animationFamily == WeaponAnimationFamily.CATALYST)
                        || bonus.refinementBonuses().size() != definition.maxRefinement)) {
                    return DataResult.error(() ->
                            "attack_damage_bonus requires a melee or catalyst family and one refinement_bonuses value per rank");
                }
                if (definition.switchBonus != null && definition.switchBonus.refinementBonuses().size() != definition.maxRefinement) {
                    return DataResult.error(() -> "weapon_switch_bonus requires one refinement_bonuses value per rank");
                }
                if (!definition.particleHealRatios.isEmpty() && definition.particleHealRatios.size() != definition.maxRefinement) {
                    return DataResult.error(() -> "particle_heal_ratios requires one value per refinement rank");
                }
                var criticalHeal = definition.criticalHitHealing;
                if (criticalHeal != null && (!definition.animationFamily.melee() || bonus == null
                        || criticalHeal.refinementRatios().size() != definition.maxRefinement)) {
                    return DataResult.error(() -> "critical_hit_healing requires a melee damage bonus and one ratio per rank");
                }
                return DataResult.success(definition);
            });

    public boolean hasSkills() {
        return timing != null;
    }
}
