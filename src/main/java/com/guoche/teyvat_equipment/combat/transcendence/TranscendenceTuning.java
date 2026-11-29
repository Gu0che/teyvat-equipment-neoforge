package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record TranscendenceTuning(Normal normal, Solve solve, Heat heat, Chair chair, Skills skills, Tactics tactics, Damage damage) {
    private static final Codec<TranscendenceTuning> PARAMETERS = RecordCodecBuilder.create(i -> i.group(
            Normal.CODEC.fieldOf("normal").forGetter(TranscendenceTuning::normal),
            Solve.CODEC.fieldOf("solve").forGetter(TranscendenceTuning::solve),
            Heat.CODEC.fieldOf("heat").forGetter(TranscendenceTuning::heat),
            Chair.CODEC.fieldOf("chair").forGetter(TranscendenceTuning::chair),
            Skills.CODEC.fieldOf("skills").forGetter(TranscendenceTuning::skills),
            Tactics.CODEC.fieldOf("tactics").forGetter(TranscendenceTuning::tactics),
            Damage.CODEC.fieldOf("damage").forGetter(TranscendenceTuning::damage)
    ).apply(i, TranscendenceTuning::new));

    static final Codec<TranscendenceTuning> CODEC = PARAMETERS.fieldOf("transcendence").codec();

    public record Normal(double normalRange, double normalWidth, double normalHeight, int comboResetTicks) {
        static final Codec<Normal> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0.1, 1024).fieldOf("normal_range").forGetter(Normal::normalRange),
                Codec.doubleRange(0, 1024).fieldOf("normal_width").forGetter(Normal::normalWidth),
                Codec.doubleRange(0, 1024).fieldOf("normal_height").forGetter(Normal::normalHeight),
                Codec.intRange(1, 72000).fieldOf("combo_reset_ticks").forGetter(Normal::comboResetTicks)
        ).apply(i, Normal::new));
    }

    public record Solve(int holdTicks, int shotIntervalTicks, int rayIntervalTicks, int firingTicks, double chargedRange, double shotWidth, double rayWidth) {
        static final Codec<Solve> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 72000).fieldOf("hold_ticks").forGetter(Solve::holdTicks),
                Codec.intRange(1, 72000).fieldOf("shot_interval_ticks").forGetter(Solve::shotIntervalTicks),
                Codec.intRange(1, 72000).fieldOf("ray_interval_ticks").forGetter(Solve::rayIntervalTicks),
                Codec.intRange(1, 72000).fieldOf("firing_ticks").forGetter(Solve::firingTicks),
                Codec.doubleRange(0.1, 1024).fieldOf("charged_range").forGetter(Solve::chargedRange),
                Codec.doubleRange(0, 1024).fieldOf("shot_width").forGetter(Solve::shotWidth),
                Codec.doubleRange(0, 1024).fieldOf("ray_width").forGetter(Solve::rayWidth)
        ).apply(i, Solve::new));
    }

    public record Heat(double heatMax, double unlockHeat, double heatPerSecond, double heatPerRay, double heldCooling, double storedCooling, double overloadAttackInterval) {
        static final Codec<Heat> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(1, 1024).fieldOf("heat_max").forGetter(Heat::heatMax),
                Codec.doubleRange(0, 1024).fieldOf("unlock_heat").forGetter(Heat::unlockHeat),
                Codec.doubleRange(0, 1024).fieldOf("heat_per_second").forGetter(Heat::heatPerSecond),
                Codec.doubleRange(0, 1024).fieldOf("heat_per_ray").forGetter(Heat::heatPerRay),
                Codec.doubleRange(0, 1024).fieldOf("held_cooling").forGetter(Heat::heldCooling),
                Codec.doubleRange(0, 1024).fieldOf("stored_cooling").forGetter(Heat::storedCooling),
                Codec.doubleRange(1, 1024).fieldOf("overload_attack_interval").forGetter(Heat::overloadAttackInterval)
        ).apply(i, Heat::new));
    }

    public record Chair(int chairTicks, double chairSpeed, double chairSprintSpeed, double chairDashSpeed, int chairDashTicks) {
        static final Codec<Chair> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 72000).fieldOf("chair_ticks").forGetter(Chair::chairTicks),
                Codec.doubleRange(0, 1024).fieldOf("chair_speed").forGetter(Chair::chairSpeed),
                Codec.doubleRange(0, 1024).fieldOf("chair_sprint_speed").forGetter(Chair::chairSprintSpeed),
                Codec.doubleRange(0, 1024).fieldOf("chair_dash_speed").forGetter(Chair::chairDashSpeed),
                Codec.intRange(1, 72000).fieldOf("chair_dash_ticks").forGetter(Chair::chairDashTicks)
        ).apply(i, Chair::new));
    }

    public record Skills(double skillTargetRange, double skillRadius, double burstRadius, double empoweredHeat, double secondShotMultiplier) {
        static final Codec<Skills> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0, 1024).fieldOf("skill_target_range").forGetter(Skills::skillTargetRange),
                Codec.doubleRange(0.1, 1024).fieldOf("skill_radius").forGetter(Skills::skillRadius),
                Codec.doubleRange(0.1, 1024).fieldOf("burst_radius").forGetter(Skills::burstRadius),
                Codec.doubleRange(0, 1024).fieldOf("empowered_heat").forGetter(Skills::empoweredHeat),
                Codec.doubleRange(0, 1024).fieldOf("second_shot_multiplier").forGetter(Skills::secondShotMultiplier)
        ).apply(i, Skills::new));
    }

    public record Tactics(double tacticsStep, int tacticsMax, int tacticsTicks, double tacticsBurstBonus) {
        static final Codec<Tactics> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0.1, 1024).fieldOf("tactics_step").forGetter(Tactics::tacticsStep),
                Codec.intRange(1, 72000).fieldOf("tactics_max").forGetter(Tactics::tacticsMax),
                Codec.intRange(1, 72000).fieldOf("tactics_ticks").forGetter(Tactics::tacticsTicks),
                Codec.doubleRange(0, 1024).fieldOf("tactics_burst_bonus").forGetter(Tactics::tacticsBurstBonus)
        ).apply(i, Tactics::new));
    }

    public record Damage(DamageScale normal, DamageScale charged, DamageScale ray, DamageScale e0, DamageScale bomb, DamageScale beam) {
        static final Codec<Damage> CODEC = RecordCodecBuilder.create(i -> i.group(
                DamageScale.CODEC.fieldOf("normal").forGetter(Damage::normal),
                DamageScale.CODEC.fieldOf("charged").forGetter(Damage::charged),
                DamageScale.CODEC.fieldOf("ray").forGetter(Damage::ray),
                DamageScale.CODEC.fieldOf("e0").forGetter(Damage::e0),
                DamageScale.CODEC.fieldOf("bomb").forGetter(Damage::bomb),
                DamageScale.CODEC.fieldOf("beam").forGetter(Damage::beam)
        ).apply(i, Damage::new));
    }
}
