package com.guoche.teyvat_equipment.combat.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SkillTiming(int capacity, int burstCost, int skillCooldown, int burstCooldown) {
    private static final Codec<Integer> TICKS = Codec.intRange(1, 72000);
    public static final Codec<SkillTiming> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 1000000).fieldOf("capacity").forGetter(SkillTiming::capacity),
            Codec.intRange(1, 1000000).fieldOf("burst_cost").forGetter(SkillTiming::burstCost),
            TICKS.fieldOf("skill_cooldown_ticks").forGetter(SkillTiming::skillCooldown),
            TICKS.fieldOf("burst_cooldown_ticks").forGetter(SkillTiming::burstCooldown)
    ).apply(instance, SkillTiming::new));

    public SkillTiming {
        if (capacity < 1 || burstCost < 1 || burstCost > capacity || skillCooldown < 1 || burstCooldown < 1) {
            throw new IllegalArgumentException("Invalid capacity, burst cost, or cooldown");
        }
    }

    public int cooldown(boolean burst) {
        return burst ? burstCooldown : skillCooldown;
    }

    public boolean canCast(double energy, long readyAt, long now, boolean burst) {
        return readyAt <= now && (!burst || Math.min(capacity, energy) >= burstCost);
    }
}
