package com.guoche.teyvat_equipment.recycling;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

public record RecyclingValues(ResourceLocation output, List<Integer> baseReturns) {
    public static final RecyclingValues DEFAULT = new RecyclingValues(
            ResourceLocation.withDefaultNamespace("amethyst_shard"), List.of(4, 8, 16, 32));
    public RecyclingValues {
        baseReturns = List.copyOf(baseReturns);
    }

    int baseReturn(int stars) {
        return baseReturns.get(stars - 1);
    }
}
