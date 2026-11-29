package com.guoche.teyvat_equipment.combat.raiden;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record RaidenTuning(DamageScale e0, DamageScale eye, DamageScale q0, DamageScale follow) {
    static final Codec<RaidenTuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DamageScale.POSITIONAL_CODEC.fieldOf("e0").forGetter(RaidenTuning::e0),
            DamageScale.POSITIONAL_CODEC.fieldOf("eye").forGetter(RaidenTuning::eye),
            DamageScale.POSITIONAL_CODEC.fieldOf("q0").forGetter(RaidenTuning::q0),
            DamageScale.POSITIONAL_CODEC.fieldOf("follow").forGetter(RaidenTuning::follow)
    ).apply(instance, RaidenTuning::new));
}
