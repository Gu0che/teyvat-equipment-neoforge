package com.guoche.teyvat_equipment.combat.pines;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record PinesTuning(DamageScale tap, DamageScale hold, DamageScale blade, DamageScale burst, DamageScale blast, DamageScale stack) {
    static final Codec<PinesTuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DamageScale.POSITIONAL_CODEC.fieldOf("tap").forGetter(PinesTuning::tap),
            DamageScale.POSITIONAL_CODEC.fieldOf("hold").forGetter(PinesTuning::hold),
            DamageScale.POSITIONAL_CODEC.fieldOf("blade").forGetter(PinesTuning::blade),
            DamageScale.POSITIONAL_CODEC.fieldOf("burst").forGetter(PinesTuning::burst),
            DamageScale.POSITIONAL_CODEC.fieldOf("blast").forGetter(PinesTuning::blast),
            DamageScale.POSITIONAL_CODEC.fieldOf("stack").forGetter(PinesTuning::stack)
    ).apply(instance, PinesTuning::new));
}
