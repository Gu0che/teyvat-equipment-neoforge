package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

record AmosTuning(int chargeTicks, double lotusRadius, double retreatDistance, int lotusDuration, double tauntRadius,
                  double lotusHealthRatio, double fieldRadius, int fieldDuration, double icicleRadius,
                  double bloomRadius, int bloomDelay, List<Double> lotusDamage, List<Double> icicleDamage,
                  List<Double> arrowDamage, List<Double> bloomDamage) {
    private static final Codec<Double> RADIUS = Codec.doubleRange(.1, 16);
    private static final Codec<Integer> DURATION = Codec.intRange(1, 1200);
    private static final Codec<List<Double>> SCALE = Codec.doubleRange(0, 100).listOf(3, 3);
    static final Codec<AmosTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(21, 200).fieldOf("charge_ticks").forGetter(AmosTuning::chargeTicks),
            RADIUS.fieldOf("lotus_radius").forGetter(AmosTuning::lotusRadius),
            Codec.doubleRange(0, 16).fieldOf("retreat_distance").forGetter(AmosTuning::retreatDistance),
            DURATION.fieldOf("lotus_duration").forGetter(AmosTuning::lotusDuration),
            RADIUS.fieldOf("taunt_radius").forGetter(AmosTuning::tauntRadius),
            Codec.doubleRange(.1, 10).fieldOf("lotus_health_ratio").forGetter(AmosTuning::lotusHealthRatio),
            RADIUS.fieldOf("field_radius").forGetter(AmosTuning::fieldRadius),
            DURATION.fieldOf("field_duration").forGetter(AmosTuning::fieldDuration),
            RADIUS.fieldOf("icicle_radius").forGetter(AmosTuning::icicleRadius),
            RADIUS.fieldOf("bloom_radius").forGetter(AmosTuning::bloomRadius),
            DURATION.fieldOf("bloom_delay").forGetter(AmosTuning::bloomDelay),
            SCALE.fieldOf("lotus_damage").forGetter(AmosTuning::lotusDamage),
            SCALE.fieldOf("icicle_damage").forGetter(AmosTuning::icicleDamage),
            SCALE.fieldOf("arrow_damage").forGetter(AmosTuning::arrowDamage),
            SCALE.fieldOf("bloom_damage").forGetter(AmosTuning::bloomDamage)
    ).apply(i, AmosTuning::new));

    static double ratio(List<Double> scale, WeaponGrowth growth) {
        return scale.get(0) + scale.get(1) * growth.enhancement()
                + scale.get(2) * (growth.refinement() - 1);
    }

    static float damage(List<Double> scale, double attack, WeaponGrowth growth) {
        return (float) (attack * ratio(scale, growth));
    }
}
