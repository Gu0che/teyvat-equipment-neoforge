package com.guoche.teyvat_equipment.state;

import com.guoche.teyvat_equipment.combat.definition.SkillTiming;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class PlayerCombatState {
    public record Meters(double energy, long skillReadyAt, long burstReadyAt, long skillWindowEnd, int skillUses) {
        public Meters(double energy, long skillReadyAt, long burstReadyAt) {
            this(energy, skillReadyAt, burstReadyAt, 0, 0);
        }
        public static final Codec<Meters> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("energy").forGetter(Meters::energy),
                Codec.LONG.fieldOf("skill_ready_at").forGetter(Meters::skillReadyAt),
                Codec.LONG.fieldOf("burst_ready_at").forGetter(Meters::burstReadyAt),
                Codec.LONG.optionalFieldOf("skill_window_end", 0L).forGetter(Meters::skillWindowEnd),
                Codec.INT.optionalFieldOf("skill_uses", 0).forGetter(Meters::skillUses)
        ).apply(instance, Meters::new));
    }

    public static final Codec<Map<ResourceLocation, Meters>> CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, Meters.CODEC);
    private static final Meters EMPTY = new Meters(0, 0, 0);

    private PlayerCombatState() {
    }

    public static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    public static Meters read(ServerPlayer player, ItemStack stack) {
        return player.getData(EquipmentRegistries.PLAYER_METERS).getOrDefault(itemId(stack), EMPTY);
    }

    public static boolean tryCast(ServerPlayer player, ItemStack stack, SkillTiming timing, boolean burst) {
        return tryCast(player, stack, timing, burst, 1);
    }

    public static boolean tryCast(ServerPlayer player, ItemStack stack, SkillTiming timing, boolean burst, int charges) {
        Meters current = read(player, stack);
        long now = now(player);
        long readyAt = burst ? current.burstReadyAt : current.skillReadyAt;
        double energy = Math.min(timing.capacity(), current.energy);
        if (!timing.canCast(energy, readyAt, now, burst)) {
            return false;
        }
        long deadline = now + timing.cooldown(burst);
        if (burst) {
            write(player, stack, new Meters(energy - timing.burstCost(), current.skillReadyAt, deadline,
                    current.skillWindowEnd, current.skillUses));
        } else if (charges == 1) {
            write(player, stack, new Meters(energy, deadline, current.burstReadyAt));
        } else {
            boolean inWindow = current.skillWindowEnd > now;
            long windowEnd = inWindow ? current.skillWindowEnd : deadline;
            int uses = inWindow ? current.skillUses + 1 : 1;
            write(player, stack, new Meters(energy, uses >= charges ? windowEnd : 0,
                    current.burstReadyAt, windowEnd, uses));
        }
        return true;
    }

    public static boolean addEnergy(ServerPlayer player, ItemStack stack, double gain) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null || !definition.hasSkills() || !Double.isFinite(gain) || gain <= 0) {
            return false;
        }
        Meters current = read(player, stack);
        double energy = Math.min(definition.timing().capacity(), current.energy + gain);
        if (energy <= current.energy) {
            return false;
        }
        write(player, stack, new Meters(energy, current.skillReadyAt, current.burstReadyAt, current.skillWindowEnd, current.skillUses));
        return true;
    }

    public static boolean consumeExpiredBurstCooldown(ServerPlayer player, ItemStack stack, long now) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null || !definition.hasSkills()) return false;
        var current = read(player, stack);
        if (current.burstReadyAt() <= 0 || current.burstReadyAt() > now) return false;
        write(player, stack, new Meters(current.energy(), current.skillReadyAt(), 0,
                current.skillWindowEnd(), current.skillUses()));
        return true;
    }

    public static void refresh(ServerPlayer player, ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        if (definition != null && definition.hasSkills()) {
            Meters current = read(player, stack);
            StackDisplay.project(stack, new StackDisplay(Math.min(current.energy, definition.timing().capacity()),
                    current.skillReadyAt, current.burstReadyAt));
        }
    }

    private static void write(ServerPlayer player, ItemStack stack, Meters meters) {
        Map<ResourceLocation, Meters> next = new HashMap<>(player.getData(EquipmentRegistries.PLAYER_METERS));
        next.put(itemId(stack), meters);
        player.setData(EquipmentRegistries.PLAYER_METERS, Map.copyOf(next));
        refresh(player, stack);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (candidate != stack && candidate.is(stack.getItem())) {
                refresh(player, candidate);
            }
        }
    }

    private static ResourceLocation itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
