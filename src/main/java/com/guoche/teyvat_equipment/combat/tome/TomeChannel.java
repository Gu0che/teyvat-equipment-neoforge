package com.guoche.teyvat_equipment.combat.tome;

import com.guoche.teyvat_equipment.combat.catalyst.CatalystWave;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.runtime.EnergyHarvest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;

/** One draw and its beam. Draw validity and the input heartbeat are owned by CatalystCombat. */
public final class TomeChannel {
    private final TomeAbility ability;
    private final TomeTuning tuning;
    private final TomeAbility.Snapshot cast;
    private final Map<UUID, Long> nextHits = new HashMap<>();
    private long beamStart = -1;
    private long nextHealth;
    private long nextEnergy;
    private int absorbed;

    TomeChannel(TomeAbility ability, TomeTuning tuning, TomeAbility.Snapshot cast, ServerPlayer owner) {
        this.ability = ability;
        this.tuning = tuning;
        this.cast = cast;
        TomeChargedEffects.begin(owner.serverLevel(), owner.getEyePosition());
    }

    public int chargeTicks() { return tuning.chargeTicks(); }
    public int beamTicks() { return tuning.beamTicks(); }
    public boolean releasing() { return beamStart >= 0; }

    public int absorbTicks(ServerPlayer owner, long age) {
        if (age < 4) return 0;
        int taken = ability.absorb(owner, 3 - absorbed);
        absorbed += taken;
        return taken * 20;
    }

    public void release(ServerPlayer owner, ItemStack weapon, long now) {
        beamStart = now;
        nextHealth = now + 10;
        owner.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
        TomeChargedEffects.release(owner.serverLevel(), owner.getEyePosition());
    }

    public boolean tick(ServerPlayer owner, long now) {
        long elapsed = now - beamStart;
        var level = owner.serverLevel();
        var from = owner.getEyePosition();
        if (elapsed >= tuning.beamTicks()) {
            TomeChargedEffects.finish(level, from);
            return false;
        }
        var end = TomeAbility.clip(owner, from, from.add(owner.getLookAngle().scale(12))).getLocation();
        if (elapsed % 2 == 0) TomeChargedEffects.beam(level, from, end, .8, elapsed);
        for (var target : CatalystWave.targets(owner, from, end, .8)) {
            UUID id = target.getUUID();
            if (now < nextHits.getOrDefault(id, Long.MIN_VALUE)) continue;
            if (SkillDamage.hit(owner, target, cast.name(), cast.amount(tuning.beam()))) {
                nextHits.put(id, now + tuning.hitInterval());
                if (now >= nextEnergy) {
                    nextEnergy = now + tuning.hitInterval();
                    EnergyHarvest.onChargedAttackHit(owner, target);
                }
            }
        }
        if (now >= nextHealth) {
            nextHealth = now + 10;
            float max = owner.getMaxHealth();
            if (!owner.isCreative() && owner.getHealth() > max * .5F) {
                owner.setHealth(Math.max(max * .5F, owner.getHealth() - max * .08F));
            }
        }
        return true;
    }
}
