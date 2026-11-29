package com.guoche.teyvat_equipment.combat.tome;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

record TomeTuning(List<Double> skill, List<Double> burst, List<Double> waterfall,
                  List<Double> heal, List<Double> beam, int chargeTicks, int beamTicks, int hitInterval) {
    private static final Codec<List<Double>> SCALE = Codec.doubleRange(0, 100).listOf(3, 3);
    private static final Codec<Integer> TICKS = Codec.intRange(1, 200);
    static final Codec<TomeTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            SCALE.fieldOf("skill_damage").forGetter(TomeTuning::skill),
            SCALE.fieldOf("burst_damage").forGetter(TomeTuning::burst),
            SCALE.fieldOf("waterfall_damage").forGetter(TomeTuning::waterfall),
            SCALE.fieldOf("drop_heal").forGetter(TomeTuning::heal),
            SCALE.fieldOf("beam_damage").forGetter(TomeTuning::beam),
            TICKS.fieldOf("charge_ticks").forGetter(TomeTuning::chargeTicks),
            TICKS.fieldOf("beam_ticks").forGetter(TomeTuning::beamTicks),
            TICKS.fieldOf("beam_hit_interval").forGetter(TomeTuning::hitInterval)
    ).apply(i, TomeTuning::new));

    static double ratio(List<Double> scale, WeaponGrowth growth) {
        return scale.get(0) + scale.get(1) * growth.enhancement() + scale.get(2) * (growth.refinement() - 1);
    }
}
