package com.guoche.teyvat_equipment.combat.jade;

import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record JadeTuning(int charges, double distance, double width, int windup, int duration, double jumpHeight,
                  double plungeRadius, Scale dash, Scale normal, Scale plunge) {
    static final Codec<JadeTuning> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 8).fieldOf("charges").forGetter(JadeTuning::charges),
            Codec.doubleRange(0, 32).fieldOf("dash_distance").forGetter(JadeTuning::distance),
            Codec.doubleRange(0.1, 8).fieldOf("dash_width").forGetter(JadeTuning::width),
            Codec.intRange(1, 400).fieldOf("windup_ticks").forGetter(JadeTuning::windup),
            Codec.intRange(1, 1200).fieldOf("duration_ticks").forGetter(JadeTuning::duration),
            Codec.doubleRange(0, 32).fieldOf("jump_height").forGetter(JadeTuning::jumpHeight),
            Codec.doubleRange(0.1, 16).fieldOf("plunge_radius").forGetter(JadeTuning::plungeRadius),
            Scale.CODEC.fieldOf("dash_damage").forGetter(JadeTuning::dash),
            Scale.CODEC.fieldOf("normal_damage").forGetter(JadeTuning::normal),
            Scale.CODEC.fieldOf("plunge_damage").forGetter(JadeTuning::plunge)
    ).apply(i, JadeTuning::new));

    record Scale(double base, double enhancement, double refinement) {
        private static final Codec<Double> PERCENT = Codec.doubleRange(0, 100);
        static final Codec<Scale> CODEC = RecordCodecBuilder.create(i -> i.group(
                PERCENT.fieldOf("base").forGetter(Scale::base),
                PERCENT.fieldOf("enhancement").forGetter(Scale::enhancement),
                PERCENT.fieldOf("refinement").forGetter(Scale::refinement)
        ).apply(i, Scale::new));

        double ratio(WeaponGrowth growth) {
            return base + enhancement * growth.enhancement() + refinement * (growth.refinement() - 1);
        }

        float damage(double attack, WeaponGrowth growth) {
            return (float) (attack * ratio(growth));
        }
    }
}
