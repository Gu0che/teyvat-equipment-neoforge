package com.guoche.teyvat_equipment.combat.skyward;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record SkywardTuning(Herald herald, Burst burst, double verticalRange) {
    private static final Codec<Integer> TICKS = Codec.intRange(1, 72000);
    private static final Codec<Double> RADIUS = Codec.doubleRange(0.1, 32);

    record Herald(double radius, double orbitRadius, double contactRadius, double teamRadius,
                  int duration, int healInterval, int orbitPeriod, int contactInterval) {
        static final Codec<Herald> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RADIUS.fieldOf("radius").forGetter(Herald::radius),
                RADIUS.fieldOf("orbit_radius").forGetter(Herald::orbitRadius),
                RADIUS.fieldOf("contact_radius").forGetter(Herald::contactRadius),
                RADIUS.fieldOf("team_radius").forGetter(Herald::teamRadius),
                TICKS.fieldOf("duration_ticks").forGetter(Herald::duration),
                TICKS.fieldOf("heal_interval_ticks").forGetter(Herald::healInterval),
                TICKS.fieldOf("orbit_period_ticks").forGetter(Herald::orbitPeriod),
                TICKS.fieldOf("contact_interval_ticks").forGetter(Herald::contactInterval)
        ).apply(instance, Herald::new));
    }

    record Burst(double radius, int windup, int duration, int healInterval) {
        static final Codec<Burst> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RADIUS.fieldOf("radius").forGetter(Burst::radius),
                TICKS.fieldOf("windup_ticks").forGetter(Burst::windup),
                TICKS.fieldOf("duration_ticks").forGetter(Burst::duration),
                TICKS.fieldOf("heal_interval_ticks").forGetter(Burst::healInterval)
        ).apply(instance, Burst::new));
    }

    static final Codec<SkywardTuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Herald.CODEC.fieldOf("herald").forGetter(SkywardTuning::herald),
            Burst.CODEC.fieldOf("burst").forGetter(SkywardTuning::burst),
            RADIUS.fieldOf("vertical_range").forGetter(SkywardTuning::verticalRange)
    ).apply(instance, SkywardTuning::new));
}
