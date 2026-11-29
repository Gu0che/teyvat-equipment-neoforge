package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

public record TranscendenceState(double heat, boolean overloaded, long heatAt, double cooled,
                                 int tactics, long tacticsUntil) {
    public static final TranscendenceState EMPTY = new TranscendenceState(0, false, 0, 0, 0, 0);
    public static final Codec<TranscendenceState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("heat").forGetter(TranscendenceState::heat),
            Codec.BOOL.fieldOf("overloaded").forGetter(TranscendenceState::overloaded),
            Codec.LONG.fieldOf("heat_at").forGetter(TranscendenceState::heatAt),
            Codec.DOUBLE.fieldOf("cooled").forGetter(TranscendenceState::cooled),
            Codec.INT.fieldOf("tactics").forGetter(TranscendenceState::tactics),
            Codec.LONG.fieldOf("tactics_until").forGetter(TranscendenceState::tacticsUntil)
    ).apply(i, TranscendenceState::new));

    public static TranscendenceState read(ItemStack stack) {
        return stack.getOrDefault(EquipmentRegistries.TRANSCENDENCE_STATE.get(), EMPTY);
    }

    void write(ItemStack stack) {
        if (!equals(read(stack))) stack.set(EquipmentRegistries.TRANSCENDENCE_STATE.get(), this);
    }

    public int tacticsAt(long now) {
        return now < tacticsUntil ? tactics : 0;
    }

    TranscendenceState expire(long now) {
        return tactics > 0 && now >= tacticsUntil
                ? new TranscendenceState(heat, overloaded, heatAt, 0, 0, 0) : this;
    }

    TranscendenceState cool(double amount, long now, TranscendenceTuning tuning) {
        double removed = Math.min(heat, amount);
        double remaining = heat - removed;
        var rules = tuning.tactics();
        double accumulated = cooled + removed;
        int gained = (int) Math.floor((accumulated + .000001) / rules.tacticsStep());
        return new TranscendenceState(remaining, overloaded && remaining >= tuning.heat().unlockHeat(),
                remaining > 0 ? now : 0, Math.max(0, accumulated - gained * rules.tacticsStep()),
                Math.min(rules.tacticsMax(), tactics + gained), gained > 0 ? now + rules.tacticsTicks() : tacticsUntil);
    }

    TranscendenceState heat(double amount, boolean lock, long now) {
        return new TranscendenceState(amount, lock, now, cooled, tactics, tacticsUntil);
    }

    TranscendenceState spend() {
        return new TranscendenceState(heat, overloaded, heatAt, cooled, 0, tacticsUntil);
    }

    public record Motion(int phase, long hiddenUntil) {
        public static final int IDLE = 0;
        public static final int CHARGING = 1;
        public static final int FIRING = 2;
        public static final Motion EMPTY = new Motion(IDLE, 0);
        public static final Codec<Motion> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("phase").forGetter(Motion::phase),
                Codec.LONG.fieldOf("hidden_until").forGetter(Motion::hiddenUntil)
        ).apply(i, Motion::new));

        public static Motion read(ItemStack stack) {
            return stack.getOrDefault(EquipmentRegistries.TRANSCENDENCE_MOTION.get(), EMPTY);
        }

        void write(ItemStack stack) {
            if (!equals(read(stack))) stack.set(EquipmentRegistries.TRANSCENDENCE_MOTION.get(), this);
        }

        static void phase(ItemStack stack, int phase) {
            new Motion(phase, read(stack).hiddenUntil).write(stack);
        }
    }
}
