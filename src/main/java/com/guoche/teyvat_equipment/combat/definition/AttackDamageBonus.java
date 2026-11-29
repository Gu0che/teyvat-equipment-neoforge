package com.guoche.teyvat_equipment.combat.definition;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

public record AttackDamageBonus(Condition condition, List<Double> refinementBonuses) {
    public static final Codec<AttackDamageBonus> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StringRepresentable.fromEnum(Condition::values).fieldOf("condition").forGetter(AttackDamageBonus::condition),
            Codec.doubleRange(0, 100).listOf(1, 5).fieldOf("refinement_bonuses").forGetter(AttackDamageBonus::refinementBonuses)
    ).apply(instance, AttackDamageBonus::new));

    public AttackDamageBonus {
        refinementBonuses = List.copyOf(refinementBonuses);
    }

    public double atRank(int rank) {
        return refinementBonuses.get(rank - 1);
    }

    public enum Condition implements StringRepresentable {
        ANY_TARGET, TARGET_IN_WATER_OR_RAIN, TARGET_IN_WATER_OR_RAIN_OR_THUNDER, TARGET_IS_SLIME_LIKE,
        ATTACKER_HEALTH_ABOVE_90_PERCENT;

        private static final TagKey<EntityType<?>> SLIME_LIKE =
                TagKey.create(Registries.ENTITY_TYPE, TeyvatEquipment.id("slime_like"));

        public boolean matches(LivingEntity attacker, LivingEntity target) {
            return switch (this) {
                case ANY_TARGET -> true;
                case ATTACKER_HEALTH_ABOVE_90_PERCENT -> attacker.getHealth() > attacker.getMaxHealth() * 0.9F;
                case TARGET_IS_SLIME_LIKE -> target.getType().is(SLIME_LIKE);
                case TARGET_IN_WATER_OR_RAIN -> target.isInWaterOrRain();
                case TARGET_IN_WATER_OR_RAIN_OR_THUNDER -> target.level().isThundering() || target.isInWaterOrRain();
            };
        }

        @Override
        public String getSerializedName() {
            return switch (this) {
                case ANY_TARGET -> "any_target";
                case ATTACKER_HEALTH_ABOVE_90_PERCENT -> "attacker_health_above_90_percent";
                case TARGET_IS_SLIME_LIKE -> "target_is_slime_like";
                case TARGET_IN_WATER_OR_RAIN -> "target_in_water_or_rain";
                case TARGET_IN_WATER_OR_RAIN_OR_THUNDER -> "target_in_water_or_rain_or_thunder";
            };
        }
    }
}
