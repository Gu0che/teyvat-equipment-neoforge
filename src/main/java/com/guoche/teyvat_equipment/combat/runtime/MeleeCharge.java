package com.guoche.teyvat_equipment.combat.runtime;

import net.minecraft.world.entity.player.Player;

public final class MeleeCharge {
    private static final float ATTACK_SAMPLE_TICKS = .5F;
    private static final float HELD_REPEAT_SAMPLE_TICKS = -.5F;
    private MeleeCharge() {}

    public static float strength(Player player) {
        // Use the same half-tick sample as Player.attack() when it scales damage.
        return player.getAttackStrengthScale(ATTACK_SAMPLE_TICKS);
    }

    public static boolean fullyRecharged(Player player) {
        return fullyRecharged(strength(player));
    }

    public static boolean readyForHeldRepeat(Player player) {
        // Held input runs after the client player tick. The server can still be one tick behind.
        return fullyRecharged(player.getAttackStrengthScale(HELD_REPEAT_SAMPLE_TICKS));
    }

    public static boolean fullyRecharged(float strength) {
        return strength >= 1;
    }
}
