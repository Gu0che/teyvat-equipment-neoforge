package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record FreedomTuning(int chargeTicks, int plungeWindow, int slowFallingTicks, double height,
                     double gatherImpulse, double targetLift, double plungeSpeed, double plungeRadius,
                     double holePull, int particlesPerHit, Launch tap, Launch charged, Autumn autumn,
                     DamageScale updraftDamage, DamageScale plungeDamage) {
    private static final Codec<Double> RADIUS = Codec.doubleRange(.5, 16);
    private static final Codec<Integer> DURATION = Codec.intRange(1, 1200);

    static final Codec<FreedomTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 200).fieldOf("charge_ticks").forGetter(FreedomTuning::chargeTicks),
            Codec.intRange(1, 200).fieldOf("plunge_window").forGetter(FreedomTuning::plungeWindow),
            Codec.intRange(1, 200).fieldOf("slow_falling_ticks").forGetter(FreedomTuning::slowFallingTicks),
            RADIUS.fieldOf("height").forGetter(FreedomTuning::height),
            Codec.doubleRange(0, 3).fieldOf("gather_impulse").forGetter(FreedomTuning::gatherImpulse),
            Codec.doubleRange(0, 1.5).fieldOf("target_lift").forGetter(FreedomTuning::targetLift),
            Codec.doubleRange(.1, 3).fieldOf("plunge_speed").forGetter(FreedomTuning::plungeSpeed),
            RADIUS.fieldOf("plunge_radius").forGetter(FreedomTuning::plungeRadius),
            Codec.doubleRange(0, 1).fieldOf("hole_pull").forGetter(FreedomTuning::holePull),
            Codec.intRange(0, 20).fieldOf("particles_per_hit").forGetter(FreedomTuning::particlesPerHit),
            Launch.CODEC.fieldOf("tap").forGetter(FreedomTuning::tap),
            Launch.CODEC.fieldOf("charged").forGetter(FreedomTuning::charged),
            Autumn.CODEC.fieldOf("autumn").forGetter(FreedomTuning::autumn),
            DamageScale.CODEC.fieldOf("updraft_damage").forGetter(FreedomTuning::updraftDamage),
            DamageScale.CODEC.fieldOf("plunge_damage").forGetter(FreedomTuning::plungeDamage)
    ).apply(i, FreedomTuning::new));

    record Launch(double radius, double velocity, double damageMultiplier, double holeRadius, int holeTicks) {
        static final Codec<Launch> CODEC = RecordCodecBuilder.create(i -> i.group(
                RADIUS.fieldOf("radius").forGetter(Launch::radius),
                Codec.doubleRange(.1, 1.5).fieldOf("velocity").forGetter(Launch::velocity),
                Codec.doubleRange(0, 100).fieldOf("damage_multiplier").forGetter(Launch::damageMultiplier),
                RADIUS.fieldOf("hole_radius").forGetter(Launch::holeRadius),
                DURATION.fieldOf("hole_ticks").forGetter(Launch::holeTicks)
        ).apply(i, Launch::new));
    }

    record Autumn(int windup, double radius, int duration, int interval, DamageScale initial, DamageScale pulse) {
        static final Codec<Autumn> CODEC = RecordCodecBuilder.<Autumn>create(i -> i.group(
                Codec.intRange(1, 200).fieldOf("windup_ticks").forGetter(Autumn::windup),
                RADIUS.fieldOf("radius").forGetter(Autumn::radius),
                DURATION.fieldOf("duration_ticks").forGetter(Autumn::duration),
                DURATION.fieldOf("pulse_interval_ticks").forGetter(Autumn::interval),
                DamageScale.CODEC.fieldOf("initial_damage").forGetter(Autumn::initial),
                DamageScale.CODEC.fieldOf("pulse_damage").forGetter(Autumn::pulse)
        ).apply(i, Autumn::new)).validate(value -> value.interval <= value.duration
                ? DataResult.success(value) : DataResult.error(() -> "pulse_interval_ticks must not exceed duration_ticks"));
    }

}
