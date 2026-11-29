package com.guoche.teyvat_equipment.combat.definition;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** An attack-damage multiplier with additive gains per enhancement and extra refinement rank. */
public record DamageScale(double base, double enhancement, double refinement) {
    private static final Codec<Double> FRACTION = Codec.doubleRange(0, 100);
    public static final Codec<DamageScale> CODEC = RecordCodecBuilder.create(i -> i.group(
            FRACTION.fieldOf("base").forGetter(DamageScale::base),
            FRACTION.fieldOf("enhancement").forGetter(DamageScale::enhancement),
            FRACTION.fieldOf("refinement").forGetter(DamageScale::refinement)
    ).apply(i, DamageScale::new));

    public static final Codec<DamageScale> POSITIONAL_CODEC = FRACTION.listOf(3, 3).xmap(
            values -> new DamageScale(values.get(0), values.get(1), values.get(2)),
            scale -> List.of(scale.base, scale.enhancement, scale.refinement));

    public double ratio(WeaponGrowth growth) {
        return base + enhancement * growth.enhancement() + refinement * (growth.refinement() - 1);
    }

    public float damage(double attack, WeaponGrowth growth) {
        return (float) (attack * ratio(growth));
    }
}
