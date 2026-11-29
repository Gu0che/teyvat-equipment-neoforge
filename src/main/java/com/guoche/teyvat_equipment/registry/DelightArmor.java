package com.guoche.teyvat_equipment.registry;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Armor that is available when Teyvat's Delight supplies the crafting and repair materials. */
final class DelightArmor {
    private static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, TeyvatEquipment.MOD_ID);

    private DelightArmor() {}

    static List<DeferredItem<ArmorItem>> registerItems(DeferredRegister.Items items) {
        if (!ModList.get().isLoaded("teyvatdelight")) return List.of();
        var armor = new ArrayList<DeferredItem<ArmorItem>>();
        registerSet(items, armor, "mora", ArmorMaterials.IRON, 15, false);
        registerSet(items, armor, "primogem", ArmorMaterials.NETHERITE, 37, true);
        registerSet(items, armor, "noctilucous_jade", ArmorMaterials.IRON, 15, false);
        registerSet(items, armor, "cor_lapis", ArmorMaterials.IRON, 15, false);
        return List.copyOf(armor);
    }

    static void registerMaterials(IEventBus bus) {
        MATERIALS.register(bus);
    }

    private static void registerSet(DeferredRegister.Items items, List<DeferredItem<ArmorItem>> armor, String name,
                                    Holder<ArmorMaterial> vanilla, int durability, boolean fireResistant) {
        TagKey<Item> repair = TagKey.create(Registries.ITEM, TeyvatEquipment.id("armor_materials/" + name));
        var material = MATERIALS.register(name, () -> {
            var base = vanilla.value();
            return new ArmorMaterial(base.defense(), base.enchantmentValue(), base.equipSound(),
                    () -> Ingredient.of(repair), List.of(new ArmorMaterial.Layer(TeyvatEquipment.id(name))),
                    base.toughness(), base.knockbackResistance());
        });
        for (var type : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)) {
            armor.add(items.register(name + "_" + type.getName(), () -> {
                var properties = new Item.Properties().durability(type.getDurability(durability));
                if (fireResistant) properties.fireResistant();
                return new ArmorItem(material, type, properties);
            }));
        }
    }
}
