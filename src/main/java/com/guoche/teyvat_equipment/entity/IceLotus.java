package com.guoche.teyvat_equipment.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

public final class IceLotus extends Mob {
    public IceLotus(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        noPhysics = true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
