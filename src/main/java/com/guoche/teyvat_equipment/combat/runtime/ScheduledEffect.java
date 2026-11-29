package com.guoche.teyvat_equipment.combat.runtime;

import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public interface ScheduledEffect {
    ResourceLocation ability();

    UUID owner();

    long dueAt();

    default void windup(ServerPlayer player, long now) {
    }

    void resolve(ServerPlayer player);
}
