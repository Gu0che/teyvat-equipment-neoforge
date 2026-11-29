package com.guoche.teyvat_equipment.client.particle;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.client.Minecraft;

/** Keeps the first sonic frame in front of the caster while the world trail remains fixed. */
public final class JadeDashCue {
    private JadeDashCue() {
    }

    public static void play(int entityId) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (client.level == null || player == null || player.getId() != entityId || client.getCameraEntity() != player
                || !client.options.getCameraType().isFirstPerson()
                || !player.getMainHandItem().is(EquipmentRegistries.JADE_SPEAR.get())) return;
        var at = player.getEyePosition().add(player.getLookAngle().scale(2.25)).add(0, -.16, 0);
        client.level.addParticle(EquipmentRegistries.JADE_SONIC_BOOM.get(), at.x, at.y, at.z, 0, 0, 0);
    }
}
