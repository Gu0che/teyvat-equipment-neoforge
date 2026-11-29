package com.guoche.teyvat_equipment.item.display;

import java.util.function.Supplier;
import net.minecraft.world.level.Level;

public final class EnergyBarContext {
    // Client setup installs the supplier; dedicated servers never resolve a client class.
    private static Supplier<Level> level = () -> null;

    private EnergyBarContext() {
    }

    public static void setLevelSupplier(Supplier<Level> supplier) {
        level = supplier;
    }

    static Level level() {
        return level.get();
    }
}
