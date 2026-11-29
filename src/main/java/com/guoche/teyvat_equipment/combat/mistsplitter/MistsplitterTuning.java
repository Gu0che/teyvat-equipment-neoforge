package com.guoche.teyvat_equipment.combat.mistsplitter;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record MistsplitterTuning(double skillRadius, double stormRadius, DamageScale hyouka, DamageScale cut, DamageScale bloom) {
    private static final Codec<Double> RADIUS = Codec.doubleRange(.5, 16);
    static final Codec<MistsplitterTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            RADIUS.fieldOf("skill_radius").forGetter(MistsplitterTuning::skillRadius),
            RADIUS.fieldOf("storm_radius").forGetter(MistsplitterTuning::stormRadius),
            DamageScale.CODEC.fieldOf("hyouka_damage").forGetter(MistsplitterTuning::hyouka),
            DamageScale.CODEC.fieldOf("cut_damage").forGetter(MistsplitterTuning::cut),
            DamageScale.CODEC.fieldOf("bloom_damage").forGetter(MistsplitterTuning::bloom)
    ).apply(i, MistsplitterTuning::new));
}
