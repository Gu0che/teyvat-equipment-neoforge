package com.guoche.teyvat_equipment.recycling;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.ToIntBiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Pending refunds for a single dimension, ordered so a busy or unloaded cauldron cannot block the others. */
final class RecyclingQueue {
    private static final int STACKS_PER_TICK = 32;
    private static final int STACKS_PER_JOB = 8;
    private static final int NEARBY_STACK_LIMIT = 64;
    private static final int JOBS_PER_TICK = 64;
    private static final int SCANS_PER_TICK = 8;

    private static final class Job {
        private final BlockPos position;
        private final ResourceLocation item;
        private int remaining;

        private Job(BlockPos position, ResourceLocation item, int remaining) {
            this.position = position;
            this.item = item;
            this.remaining = remaining;
        }
    }

    private final ArrayDeque<Job> pending = new ArrayDeque<>();
    private final Map<BlockPos, Integer> roomByCauldron = new HashMap<>();
    private final ToIntBiFunction<ServerLevel, BlockPos> countNearbyOutputs;
    private long budgetTick = Long.MIN_VALUE;
    private int available;

    RecyclingQueue() {
        this(LavaCauldronRecycling::nearbyOutputs);
    }

    RecyclingQueue(ToIntBiFunction<ServerLevel, BlockPos> countNearbyOutputs) {
        this.countNearbyOutputs = countNearbyOutputs;
    }

    void enqueue(ServerLevel level, BlockPos position, Item output, int count) {
        Job job = new Job(position.immutable(), BuiltInRegistries.ITEM.getKey(output), count);
        pending.addLast(job);
        updateBudget(level);
        // Older work has already had its turn at the start of this tick.
        if (available > 0) emit(level, job);
        if (job.remaining == 0) pending.removeLastOccurrence(job);
    }

    boolean drain(ServerLevel level) {
        updateBudget(level);
        boolean changed = false;
        int candidates = Math.min(pending.size(), JOBS_PER_TICK);
        for (int index = 0; index < candidates && available > 0; index++) {
            Job job = pending.removeFirst();
            try {
                changed |= emit(level, job);
            } finally {
                if (job.remaining > 0) pending.addLast(job);
            }
        }
        return changed;
    }

    private void updateBudget(ServerLevel level) {
        long now = level.getServer().getTickCount();
        if (budgetTick != now) {
            budgetTick = now;
            available = STACKS_PER_TICK;
            roomByCauldron.clear();
        }
    }

    private boolean emit(ServerLevel level, Job job) {
        if (!level.isPositionEntityTicking(job.position)) return false;
        Item item = BuiltInRegistries.ITEM.get(job.item);
        if (item == Items.AIR) return false;
        if (!roomByCauldron.containsKey(job.position) && roomByCauldron.size() >= SCANS_PER_TICK) return false;
        int room = roomByCauldron.computeIfAbsent(job.position, position ->
                Math.max(0, NEARBY_STACK_LIMIT - countNearbyOutputs.applyAsInt(level, position)));
        if (room == 0) return false;

        int stackSize = new ItemStack(item).getMaxStackSize();
        int batch = Math.min(Math.min(room, available), STACKS_PER_JOB);
        double angle = level.random.nextDouble() * Math.PI * 2;
        int before = job.remaining;
        for (int index = 0; index < batch && job.remaining > 0; index++) {
            int count = Math.min(stackSize, job.remaining);
            available--;
            var drop = LavaCauldronRecycling.eject(level, job.position, new ItemStack(item, count), angle + index * Math.PI / 4);
            if (drop == null) break;
            job.remaining -= count;
            // One ejected stack can count against several nearby cauldrons.
            roomByCauldron.replaceAll((position, remaining) ->
                    LavaCauldronRecycling.outputArea(position).intersects(drop.getBoundingBox())
                            ? Math.max(0, remaining - 1) : remaining);
        }
        return job.remaining != before;
    }

    CompoundTag save(CompoundTag tag) {
        ListTag jobs = new ListTag();
        for (Job job : pending) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", job.position.asLong());
            entry.putString("item", job.item.toString());
            entry.putInt("remaining", job.remaining);
            jobs.add(entry);
        }
        tag.put("pending", jobs);
        return tag;
    }

    static RecyclingQueue load(CompoundTag tag) {
        RecyclingQueue result = new RecyclingQueue();
        ListTag jobs = tag.getList("pending", Tag.TAG_COMPOUND);
        for (int index = 0; index < jobs.size(); index++) {
            CompoundTag entry = jobs.getCompound(index);
            ResourceLocation item = ResourceLocation.tryParse(entry.getString("item"));
            int remaining = entry.getInt("remaining");
            if (item != null && remaining > 0 && entry.contains("pos", Tag.TAG_LONG)) {
                result.pending.addLast(new Job(BlockPos.of(entry.getLong("pos")), item, remaining));
            }
        }
        return result;
    }
}
