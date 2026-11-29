package com.guoche.teyvat_equipment.combat.skyward;

import com.guoche.teyvat_equipment.combat.definition.SkillTiming;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public final class SkywardAbility implements WeaponAbility {
    private final Map<ServerLevel, World> worlds = new IdentityHashMap<>();
    private final ResourceLocation abilityId;
    private final SkillTiming timing;
    private final SkywardTuning tuning;
    private final SkywardParameters multipliers;

    public SkywardAbility(WeaponDefinitions.Entry entry) {
        abilityId = entry.definition().ability();
        timing = entry.definition().timing();
        tuning = entry.decode(SkywardTuning.CODEC);
        multipliers = entry.decode(SkywardParameters.CODEC);
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        var state = worlds.computeIfAbsent(owner.serverLevel(), ignored -> new World());
        WeaponGrowth growth = WeaponGrowth.read(stack);
        var weapon = stack.getHoverName().copy();
        float attack = (float) Math.max(0, owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (burst) {
            var params = tuning.burst();
            long dueAt = PlayerCombatState.now(owner) + params.windup();
            CombatRuntime.schedule(owner.serverLevel(), new FortuneBurst(abilityId, owner.getUUID(), dueAt, params,
                    tuning.verticalRange(), weapon, (float) (attack * multipliers.burstDamage().value(growth)),
                    (float) (attack * multipliers.markHeal().value(growth)), state));
            SkywardVisuals.beginBurst(owner);
        } else {
            state.heralds.put(owner.getUUID(), new HeraldOfFrost(owner, weapon, growth, attack, tuning, multipliers));
        }
    }

    @Override
    public void tick(ServerLevel level) {
        World state = worlds.get(level);
        if (state != null && state.tick(level, abilityId)) {
            worlds.remove(level);
        }
    }

    @Override
    public void unload(ServerLevel level) {
        worlds.remove(level);
    }

    @Override
    public void ownerLeft(UUID owner) {
        for (World state : worlds.values()) {
            state.heralds.remove(owner);
            state.marks.values().removeIf(mark -> mark.owner.equals(owner));
            state.talismanReady.remove(owner);
            state.soundReady.remove(owner);
        }
    }

    @Override
    public void onMelee(ServerPlayer attacker) {
        World state = worlds.get(attacker.serverLevel());
        var herald = state == null ? null : state.heralds.get(attacker.getUUID());
        if (herald != null && attacker.isAlive() && !attacker.isSpectator()) {
            herald.healOnMelee(attacker, state);
        }
    }

    @Override
    public void onDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source) {
        World state = worlds.get(attacker.serverLevel());
        if (state == null) {
            return;
        }
        Mark mark = state.marks.get(victim);
        long now = attacker.serverLevel().getGameTime();
        if (mark != null && !victim.isSpectator() && now < mark.expiresAt && state.validOwner(attacker.serverLevel(), mark.owner) != null
                && state.talismanReady.getOrDefault(attacker.getUUID(), 0L) <= now && state.heal(attacker, mark.heal)) {
            state.talismanReady.put(attacker.getUUID(), now + mark.healInterval);
        }
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        SkywardTooltip.append(stack, lines, timing, tuning, multipliers);
    }

    private record FortuneBurst(ResourceLocation ability, UUID owner, long dueAt, SkywardTuning.Burst params,
                                double verticalRange, Component weapon, float damage, float heal, World state)
            implements ScheduledEffect {
        @Override
        public void windup(ServerPlayer player, long now) {
            int age = params.windup() - (int) (dueAt - now);
            if (age > 0 && age % 2 == 0) {
                SkywardVisuals.windup(player, age, age / (double) params.windup());
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            long appliedAt = player.serverLevel().getGameTime();
            for (LivingEntity victim : SkillTargets.around(player, params.radius(), verticalRange)) {
                if (SkillDamage.hit(player, victim, weapon, damage) && victim.isAlive()) {
                    state.applyMark(player.serverLevel(), victim,
                            new Mark(owner, appliedAt, appliedAt + params.duration(), heal, params.healInterval()));
                }
            }
            SkywardVisuals.burst(player, params.radius());
        }
    }

    private record Mark(UUID owner, long appliedAt, long expiresAt, float heal, int healInterval) {
    }

    static final class World {
        private final Map<UUID, HeraldOfFrost> heralds = new HashMap<>();
        private final Map<LivingEntity, Mark> marks = new IdentityHashMap<>();
        private final Map<UUID, Long> talismanReady = new HashMap<>();
        private final Map<UUID, Long> soundReady = new HashMap<>();

        void applyMark(ServerLevel level, LivingEntity victim, Mark mark) {
            Mark old = marks.get(victim);
            if (old == null || old.expiresAt <= level.getGameTime() || validOwner(level, old.owner) == null || old.heal <= mark.heal) {
                marks.put(victim, mark);
            }
        }

        boolean tick(ServerLevel level, ResourceLocation abilityId) {
            long now = level.getGameTime();
            var heraldsAtStart = Map.copyOf(heralds);
            heraldsAtStart.forEach((id, herald) -> {
                ServerPlayer owner = validOwner(level, id);
                if (owner == null || !herald.tick(owner, this)) {
                    heralds.remove(id, herald);
                }
            });
            marks.entrySet().removeIf(entry -> {
                LivingEntity victim = entry.getKey();
                Mark mark = entry.getValue();
                return !victim.isAlive() || victim.isRemoved() || victim.isSpectator() || victim.level() != level
                        || mark.expiresAt <= now || validOwner(level, mark.owner) == null;
            });
            marks.forEach((victim, mark) -> {
                long age = now - mark.appliedAt;
                if (age > 0 && age % 10 == 0) {
                    SkywardVisuals.mark(level, victim);
                }
            });
            talismanReady.values().removeIf(ready -> ready <= now);
            soundReady.values().removeIf(ready -> ready <= now);
            // A scheduled burst may still hold this world's state during its windup.
            return heralds.isEmpty() && marks.isEmpty() && talismanReady.isEmpty() && soundReady.isEmpty()
                    && CombatRuntime.pending(level).stream().noneMatch(effect -> effect.ability().equals(abilityId));
        }

        ServerPlayer validOwner(ServerLevel level, UUID id) {
            return level.getPlayerByUUID(id) instanceof ServerPlayer owner && owner.isAlive()
                    && !owner.isRemoved() && !owner.isSpectator() ? owner : null;
        }

        boolean heal(ServerPlayer player, float amount) {
            float before = player.getHealth();
            if (!player.isAlive() || player.isSpectator() || !Float.isFinite(amount)
                    || amount <= 0 || before >= player.getMaxHealth()) {
                return false;
            }
            player.heal(amount);
            if (player.getHealth() <= before) {
                return false;
            }
            long now = player.serverLevel().getGameTime();
            boolean sound = soundReady.getOrDefault(player.getUUID(), 0L) <= now;
            SkywardVisuals.heal(player, sound);
            if (sound) {
                soundReady.put(player.getUUID(), now + 20);
            }
            return true;
        }
    }
}
