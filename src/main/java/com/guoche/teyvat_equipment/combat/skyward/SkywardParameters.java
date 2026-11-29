package com.guoche.teyvat_equipment.combat.skyward;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record SkywardParameters(Scaling initial, Scaling contact, Scaling hitHeal, Scaling periodicHeal,
                         Scaling burstDamage, Scaling markHeal) {
    static final Codec<SkywardParameters> CODEC = RecordCodecBuilder.<SkywardParameters>create(instance -> instance.group(
            Scaling.CODEC.fieldOf("initial").forGetter(SkywardParameters::initial),
            Scaling.CODEC.fieldOf("contact").forGetter(SkywardParameters::contact),
            Scaling.CODEC.fieldOf("hit_heal").forGetter(SkywardParameters::hitHeal),
            Scaling.CODEC.fieldOf("periodic_heal").forGetter(SkywardParameters::periodicHeal),
            Scaling.CODEC.fieldOf("burst_damage").forGetter(SkywardParameters::burstDamage),
            Scaling.CODEC.fieldOf("mark_heal").forGetter(SkywardParameters::markHeal)
    ).apply(instance, SkywardParameters::new)).fieldOf("multipliers").codec();

    record Scaling(double base, double enhancement, double refinement) {
        private static final Codec<Double> RATIO = Codec.doubleRange(0, 100);
        static final Codec<Scaling> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RATIO.fieldOf("base").forGetter(Scaling::base),
                RATIO.fieldOf("enhancement").forGetter(Scaling::enhancement),
                RATIO.fieldOf("refinement").forGetter(Scaling::refinement)
        ).apply(instance, Scaling::new));

        double value(WeaponGrowth growth) {
            return base + enhancement * growth.enhancement() + refinement * (growth.refinement() - 1);
        }
    }
}
