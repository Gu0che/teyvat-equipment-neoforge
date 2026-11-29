package com.guoche.teyvat_equipment.client.animation;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.entity.player.Player;

final class PlayerAnimationStore {
    static final class Animations {
        final PolearmPresentation.State polearm = new PolearmPresentation.State();
        final BowRecoveryMotion bow = new BowRecoveryMotion();
        final WeaponEquipMotion equip = new WeaponEquipMotion();
        final CatalystPresentation.State catalyst = new CatalystPresentation.State();
        final ClaymorePresentation.State claymore = new ClaymorePresentation.State();
        final SwordPresentation.State sword = new SwordPresentation.State();
    }

    private static final Map<Player, Animations> PLAYERS = new IdentityHashMap<>();

    private PlayerAnimationStore() {}

    static Animations of(Player player) {
        return PLAYERS.computeIfAbsent(player, ignored -> new Animations());
    }

    static Animations get(Player player) {
        return PLAYERS.get(player);
    }

    static void retain(Collection<? extends Player> players) {
        PLAYERS.keySet().retainAll(players);
    }

    static void clear() {
        PLAYERS.clear();
    }
}
