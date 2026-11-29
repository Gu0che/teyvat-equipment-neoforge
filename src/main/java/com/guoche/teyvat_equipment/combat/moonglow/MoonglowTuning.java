package com.guoche.teyvat_equipment.combat.moonglow;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

record MoonglowTuning(List<Double> pulse, List<Double> heal, List<Double> burst, List<Double> wave,
                      List<Double> waveHeal, List<Double> enhancedPulse) {
    private static final Codec<List<Double>> SCALE = Codec.doubleRange(0, 100).listOf(3, 3);
    static final Codec<MoonglowTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            SCALE.fieldOf("pulse_damage").forGetter(MoonglowTuning::pulse),
            SCALE.fieldOf("pulse_heal").forGetter(MoonglowTuning::heal),
            SCALE.fieldOf("burst_damage").forGetter(MoonglowTuning::burst),
            SCALE.fieldOf("wave_damage").forGetter(MoonglowTuning::wave),
            SCALE.fieldOf("wave_heal").forGetter(MoonglowTuning::waveHeal),
            SCALE.fieldOf("enhanced_pulse").forGetter(MoonglowTuning::enhancedPulse)
    ).apply(i, MoonglowTuning::new));

    static double ratio(List<Double> scale, WeaponGrowth growth) {
        return scale.get(0) + scale.get(1) * growth.enhancement() + scale.get(2) * (growth.refinement() - 1);
    }
}
