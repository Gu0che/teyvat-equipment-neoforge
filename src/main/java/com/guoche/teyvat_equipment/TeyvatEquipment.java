package com.guoche.teyvat_equipment;

import com.guoche.teyvat_equipment.platform.neoforge.CombatEvents;
import com.guoche.teyvat_equipment.command.EquipmentCommands;
import com.guoche.teyvat_equipment.config.EquipmentConfig;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.network.BowDrawNetwork;
import com.guoche.teyvat_equipment.network.CatalystNetwork;
import com.guoche.teyvat_equipment.network.QuickBurstNetwork;
import com.guoche.teyvat_equipment.network.SkillPoseNetwork;
import com.guoche.teyvat_equipment.network.TranscendenceNetwork;
import com.guoche.teyvat_equipment.network.TeaChairNetwork;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(TeyvatEquipment.MOD_ID)
public final class TeyvatEquipment {
    public static final String MOD_ID = "teyvat_equipment";

    public TeyvatEquipment(IEventBus modBus, ModContainer container) {
        EquipmentConfig.register(container);
        modBus.addListener(EquipmentConfig::onLoading);
        modBus.addListener(EquipmentConfig::onReloading);
        EquipmentRegistries.register(modBus);
        modBus.addListener(SkillPoseNetwork::register);
        modBus.addListener(QuickBurstNetwork::register);
        modBus.addListener(BowDrawNetwork::register);
        modBus.addListener(CatalystNetwork::register);
        modBus.addListener(TranscendenceNetwork::register);
        modBus.addListener(TeaChairNetwork::register);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.addListener(EquipmentCommands::register);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
