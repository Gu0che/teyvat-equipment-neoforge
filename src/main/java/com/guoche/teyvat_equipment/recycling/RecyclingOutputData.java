package com.guoche.teyvat_equipment.recycling;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID)
public final class RecyclingOutputData extends SavedData {
    private static final String ID = "teyvat_equipment_cauldron_outputs";
    private static final Factory<RecyclingOutputData> FACTORY = new Factory<>(
            () -> new RecyclingOutputData(new RecyclingQueue()),
            (tag, registries) -> new RecyclingOutputData(RecyclingQueue.load(tag)), null);

    private final RecyclingQueue queue;

    private RecyclingOutputData(RecyclingQueue queue) {
        this.queue = queue;
    }

    static void enqueue(ServerLevel level, BlockPos position, Item output, int count) {
        RecyclingOutputData data = get(level);
        data.setDirty();
        data.queue.enqueue(level, position, output, count);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            RecyclingOutputData data = get(level);
            if (data.queue.drain(level)) data.setDirty();
        }
    }

    private static RecyclingOutputData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, ID);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return queue.save(tag);
    }
}
