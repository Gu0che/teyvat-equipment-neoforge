package com.guoche.teyvat_equipment.combat.definition;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum WeaponAnimationFamily implements StringRepresentable {
    NONE("none"),
    SWORD("sword"),
    POLEARM("polearm"),
    CLAYMORE("claymore"),
    BOW("bow"),
    CATALYST("catalyst");

    public static final Codec<WeaponAnimationFamily> CODEC = StringRepresentable.fromEnum(WeaponAnimationFamily::values);
    private final String name;

    WeaponAnimationFamily(String name) {
        this.name = name;
    }

    public boolean melee() {
        return this == SWORD || this == POLEARM || this == CLAYMORE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
