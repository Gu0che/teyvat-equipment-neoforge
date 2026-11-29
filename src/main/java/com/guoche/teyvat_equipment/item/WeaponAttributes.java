package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

final class WeaponAttributes {
    private static final double PLAYER_BASE_DAMAGE = 1;
    private static final float PLAYER_BASE_ATTACK_SPEED = 4;

    private WeaponAttributes() {
    }

    static double damageModifier(WeaponDefinition definition) {
        return definition.attackDamage() - PLAYER_BASE_DAMAGE;
    }

    static ItemAttributeModifiers mainHand(WeaponDefinition definition) {
        var attributes = ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damageModifier(definition),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        float speed = definition.attackSpeed() - PLAYER_BASE_ATTACK_SPEED;
        if (speed != 0) {
            attributes.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed,
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        return attributes.build();
    }
}
