package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.combat.catalyst.CatalystWave;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.EnergyHarvest;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.SandroneAttackEffect;
import com.guoche.teyvat_equipment.entity.TeaChair;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.guoche.teyvat_equipment.mixin.combat.LivingEquipmentSync;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class TranscendenceAttack implements AbilitySessions.Session {
    private static final int INPUT_TIMEOUT = 15;
    private static final int FLIGHT_TICKS = 12;
    private final TranscendenceTuning tuning;
    private final Map<ItemStack, Clocks> clocks = new IdentityHashMap<>();
    private Press press;
    private long lastPressTick = Long.MIN_VALUE;
    private int lastSequence = -1;

    TranscendenceAttack(TranscendenceTuning tuning) {
        this.tuning = tuning;
    }

    static boolean valid(ServerPlayer player, int slot) {
        return player.getInventory().selected == slot && player.isAlive() && !player.isRemoved()
                && !player.isSpectator() && !player.isSleeping() && !player.isUsingItem()
                && player.containerMenu == player.inventoryMenu;
    }

    void input(ServerPlayer owner, ItemStack weapon, TranscendenceAbility.Input command, int slot, int sequence) {
        long now = owner.serverLevel().getGameTime();
        if (command == TranscendenceAbility.Input.PRESS) {
            if (sequence <= lastSequence || lastPressTick == now || press != null) return;
            lastSequence = sequence;
            lastPressTick = now;
            TeaChair.detach(owner);
            owner.resetLastActionTime();
            ((LivingEquipmentSync) owner).teyvatEquipment$syncEquipment();
            press = new Press(weapon, slot, sequence, now, owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
            TranscendenceState.Motion.phase(weapon, TranscendenceState.Motion.CHARGING);
            return;
        }
        if (press == null || press.weapon != weapon || press.slot != slot || press.sequence != sequence) return;
        boolean fresh = now - press.lastSeen <= INPUT_TIMEOUT;
        switch (command) {
            case HOLD -> { if (fresh) press.lastSeen = now; }
            case RELEASE -> {
                boolean tap = fresh && now - press.started < tuning.solve().holdTicks();
                discard();
                if (tap) normal(owner, weapon, now);
            }
            case CANCEL -> discard();
            case PRESS -> throw new IllegalStateException("Press was already handled");
        }
    }

    boolean firing(ItemStack stack) {
        return press != null && press.weapon == stack && press.firing;
    }

    void clearHeat(ItemStack stack) {
        discard();
        var cooldowns = clocks.get(stack);
        if (cooldowns != null) {
            cooldowns.nextShot = 0;
            cooldowns.nextRay = 0;
        }
    }

    boolean tick(ServerPlayer owner) {
        clocks.keySet().removeIf(stack -> !owner.getInventory().contains(candidate -> candidate == stack));
        if (press == null) return false;
        long now = owner.serverLevel().getGameTime();
        if (now - press.lastSeen > INPUT_TIMEOUT || !valid(owner, press.slot) || owner.getMainHandItem() != press.weapon) {
            discard();
            return false;
        }
        if (now - press.started < tuning.solve().holdTicks() || press.finished) return false;
        var state = TranscendenceState.read(press.weapon).expire(now);
        var cooldowns = clocks.computeIfAbsent(press.weapon, ignored -> new Clocks());
        if (!press.firing) {
            if (state.overloaded()) {
                finish();
                return false;
            }
            press.firing = true;
            press.fireStart = now;
            if (cooldowns.nextRay <= now) cooldowns.nextRay = now + tuning.solve().rayIntervalTicks() - 1;
            TranscendenceState.Motion.phase(press.weapon, TranscendenceState.Motion.FIRING);
            TranscendenceVisuals.begin(owner.serverLevel(), owner.getEyePosition());
        }
        fire(owner, press, state, cooldowns, now);
        return false;
    }

    private void fire(ServerPlayer owner, Press current, TranscendenceState state, Clocks clocks, long now) {
        var heat = tuning.heat();
        var solve = tuning.solve();
        double amount = state.heat() + heat.heatPerSecond() / 20;
        Vec3 end = TranscendenceTargeting.beamEnd(owner, solve.chargedRange());
        if (now >= clocks.nextShot) {
            clocks.nextShot = now + solve.shotIntervalTicks();
            trace(owner, current, end, false);
            TranscendenceVisuals.missile(owner, TranscendenceTargeting.shoulder(owner), end);
        }
        if (now >= clocks.nextRay) {
            clocks.nextRay = now + solve.rayIntervalTicks();
            amount += heat.heatPerRay();
            trace(owner, current, end, true);
        }
        boolean overload = amount >= heat.heatMax() - .001 || now - current.fireStart + 1 >= solve.firingTicks();
        state.heat(overload ? heat.heatMax() : amount, overload, now).write(current.weapon);
        if (overload && press == current) {
            finish();
            TranscendenceVisuals.overheat(owner.serverLevel(), owner.getEyePosition());
        }
    }

    private void finish() {
        press.finished = true;
        press.firing = false;
        TranscendenceState.Motion.phase(press.weapon, TranscendenceState.Motion.IDLE);
    }

    @Override
    public void discard() {
        if (press == null) return;
        TranscendenceState.Motion.phase(press.weapon, TranscendenceState.Motion.IDLE);
        press = null;
    }

    private void trace(ServerPlayer owner, Press current, Vec3 end, boolean ray) {
        var damage = ray ? tuning.damage().ray() : tuning.damage().charged();
        double width = ray ? tuning.solve().rayWidth() : tuning.solve().shotWidth();
        var targets = CatalystWave.targets(owner, owner.getEyePosition(), end, width);
        LivingEntity firstHit = null;
        for (var target : targets) {
            if (!SkillDamage.hit(owner, target, current.snapshot.getHoverName(), damage.damage(current.attack, current.growth))) continue;
            if (!ray) CombatRuntime.normalAttackHit(owner, target);
            if (firstHit == null) firstHit = target;
            if (ray) TranscendenceVisuals.rayImpact(owner.serverLevel(), target.getBoundingBox().getCenter());
        }
        if (ray) {
            var level = owner.serverLevel();
            if (firstHit == null) TranscendenceVisuals.rayImpact(level, end);
            Vec3 impact = firstHit == null ? end : firstHit.getBoundingBox().getCenter();
            TranscendenceVisuals.rayImpactSound(level, impact);
        }
        if (firstHit != null) EnergyHarvest.onChargedAttackHit(owner, firstHit);
    }

    private void normal(ServerPlayer owner, ItemStack weapon, long now) {
        var clock = clocks.computeIfAbsent(weapon, ignored -> new Clocks());
        if (now < clock.nextNormal) return;
        if (now >= clock.comboExpires) clock.combo = 0;
        int combo = clock.combo;
        clock.combo = (combo + 1) % 3;
        clock.comboExpires = now + tuning.normal().comboResetTicks() + 1;
        double interval = 20 / Math.max(.1, owner.getAttributeValue(Attributes.ATTACK_SPEED));
        if (TranscendenceState.read(weapon).overloaded()) interval *= tuning.heat().overloadAttackInterval();
        clock.nextNormal = now + (int) Math.ceil(interval);

        Vec3 origin = owner.position();
        Vec3 direction = TranscendenceTargeting.forward(owner);
        Vec3 center = TranscendenceTargeting.normalCenter(owner, origin, direction, combo, tuning.normal());
        SandroneAttackEffect.sword(owner, WeaponGrowth.fullyUpgraded(weapon), combo, center, FLIGHT_TICKS);
        new TranscendenceState.Motion(TranscendenceState.Motion.IDLE, now + FLIGHT_TICKS).write(weapon);
        TranscendenceVisuals.sweep(owner.serverLevel(), center, direction, combo, tuning.normal().normalWidth());
        float amount = tuning.damage().normal().damage(owner.getAttributeValue(Attributes.ATTACK_DAMAGE), WeaponGrowth.read(weapon));
        CombatRuntime.schedule(owner.serverLevel(), new NormalHit(owner.getUUID(), now + (combo == 2 ? 7 : 3),
                weapon.getHoverName(), origin, direction, center, combo, tuning.normal(), amount));
        owner.resetAttackStrengthTicker();
    }

    private record NormalHit(UUID owner, long dueAt, net.minecraft.network.chat.Component weapon, Vec3 origin,
                             Vec3 direction, Vec3 center, int combo, TranscendenceTuning.Normal rules,
                             float damage) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return WeaponDefinitions.TRANSCENDENCE; }

        @Override
        public void resolve(ServerPlayer player) {
            List<LivingEntity> targets = TranscendenceTargeting.normal(player, origin, direction, center, combo, rules);
            LivingEntity first = null;
            for (var target : targets) {
                if (SkillDamage.hit(player, target, weapon, damage) && first == null) first = target;
            }
            if (first != null) EnergyHarvest.onChargedAttackHit(player, first);
            TranscendenceVisuals.impact(player.serverLevel(), center, combo == 2 ? 2 : 1);
        }
    }

    private static final class Clocks {
        long nextNormal, comboExpires, nextShot, nextRay;
        int combo;
    }

    private static final class Press {
        final ItemStack weapon, snapshot;
        final WeaponGrowth growth;
        final double attack;
        final int slot, sequence;
        final long started;
        long lastSeen, fireStart;
        boolean firing, finished;

        Press(ItemStack weapon, int slot, int sequence, long started, double attack) {
            this.weapon = weapon;
            this.snapshot = weapon.copy();
            this.growth = WeaponGrowth.read(weapon);
            this.slot = slot;
            this.sequence = sequence;
            this.started = started;
            this.lastSeen = started;
            this.attack = attack;
        }
    }
}
