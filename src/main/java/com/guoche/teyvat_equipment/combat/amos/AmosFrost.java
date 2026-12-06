package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.config.EquipmentConfig;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class AmosFrost {
    private static final ResourceLocation ID = WeaponDefinitions.AMOS_BOW;
    private final AmosTuning tuning;
    private final Map<AbstractArrow, Shot> shots = new IdentityHashMap<>();

    AmosFrost(AmosTuning tuning) {
        this.tuning = tuning;
    }

    void chargeCue(ServerPlayer owner, int ticks) {
        if (ticks == 20 || ticks == tuning.chargeTicks()) {
            boolean frostflake = ticks == tuning.chargeTicks();
            Vec3 tip = owner.getEyePosition().add(owner.getLookAngle().scale(.75));
            owner.serverLevel().playSound(null, tip.x, tip.y, tip.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, frostflake ? .3F : .15F, frostflake ? 1.8F : 1.2F);
        }
    }

    void trackShot(ServerPlayer owner, AbstractArrow arrow, ItemStack weapon, int ticks) {
        var levels = WeaponGrowth.read(weapon);
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        shots.put(arrow, new Shot(owner, weapon.getHoverName().copy(), ticks >= 20, ticks >= tuning.chargeTicks(),
                AmosTuning.damage(tuning.arrowDamage(), attack, levels),
                AmosTuning.damage(tuning.bloomDamage(), attack, levels), PlayerCombatState.now(owner) + 1200));
    }

    /** Returns true only when a frostflake replaces the standard arrow impact. */
    boolean impact(AbstractArrow arrow, HitResult impact) {
        Shot shot = shots.get(arrow);
        if (shot == null || !AmosAbility.valid(shot.owner, arrow.level())) return false;
        if (!shot.frostflake) return false;
        if (impact instanceof EntityHitResult hit) {
            if (!(hit.getEntity() instanceof LivingEntity target)) return false;
            if (!SkillTargets.validTarget(shot.owner, target)) {
                shots.remove(arrow);
                arrow.discard();
                return true;
            }
            if (SkillDamage.hit(shot.owner, target, shot.weapon, shot.directDamage)) {
                CombatRuntime.normalAttackHit(shot.owner, target);
                rollChargedParticle(shot, target);
            }
        }
        shots.remove(arrow);
        Vec3 at = impact.getLocation();
        var level = shot.owner.serverLevel();
        var shape = new FrostflakeBloomShape(at, tuning.bloomRadius());
        FrostflakeBloomEffects.gather(level, shape, 0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 10, .15, .12, .15, .015);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .35F, 1.4F);
        CombatRuntime.schedule(level, new FrostBloom(shot.owner.getUUID(),
                PlayerCombatState.now(shot.owner) + tuning.bloomDelay(), shape, shot.weapon, shot.bloomDamage));
        arrow.discard();
        return true;
    }

    void onDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source) {
        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            var shot = shots.get(arrow);
            if (shot != null && shot.owner == attacker && !shot.frostflake) rollChargedParticle(shot, victim);
        }
    }

    private static void rollChargedParticle(Shot shot, LivingEntity victim) {
        if (!shot.full || shot.particleRolled) return;
        shot.particleRolled = true;
        if (shot.owner.getRandom().nextDouble() < EquipmentConfig.chargedAttackParticleChance()) {
            ElementalParticle.spawn(shot.owner, victim.getBoundingBox().getCenter(), 1);
        }
    }

    void tick(ServerLevel level) {
        for (var entry : List.copyOf(shots.entrySet())) {
            var arrow = entry.getKey();
            var shot = entry.getValue();
            if (arrow.level() != level) continue;
            if (arrow.isRemoved() || !AmosAbility.valid(shot.owner, level) || PlayerCombatState.now(shot.owner) >= shot.expires) {
                shots.remove(arrow);
            } else {
                if (shot.frostflake && level.getGameTime() % 2 == 0 && arrow.getDeltaMovement().lengthSqr() > .01) {
                    AmosVisuals.frost(level, arrow.position(), 2, .12);
                }
            }
        }
    }

    void ownerLeft(UUID owner) {
        shots.values().removeIf(shot -> shot.owner.getUUID().equals(owner));
    }

    void unload(ServerLevel level) {
        shots.keySet().removeIf(arrow -> arrow.level() == level);
    }

    private final class FrostBloom implements ScheduledEffect {
        private final UUID owner;
        private final long dueAt;
        private final FrostflakeBloomShape shape;
        private final Component weapon;
        private final float damage;

        FrostBloom(UUID owner, long dueAt, FrostflakeBloomShape shape, Component weapon, float damage) {
            this.owner = owner;
            this.dueAt = dueAt;
            this.shape = shape;
            this.weapon = weapon;
            this.damage = damage;
        }

        @Override public UUID owner() { return owner; }
        @Override public long dueAt() { return dueAt; }
        @Override public ResourceLocation ability() { return ID; }

        @Override
        public void windup(ServerPlayer player, long now) {
            long elapsed = now - (dueAt - tuning.bloomDelay());
            if (elapsed > 0 && elapsed % 2 == 0) {
                FrostflakeBloomEffects.gather(player.serverLevel(), shape, elapsed / (double) tuning.bloomDelay());
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            var level = player.serverLevel();
            AmosArea.damage(player, shape.contact(), shape.apex(), shape.radius(), weapon, damage, false);
            FrostflakeBloomEffects.begin(level, shape);
            FrostflakeBloomEffects.step(level, shape, 0);
            CombatRuntime.schedule(level, new BloomOpening(owner, dueAt + FrostflakeBloomEffects.DURATION_TICKS, shape));
        }
    }

    private record BloomOpening(UUID owner, long dueAt, FrostflakeBloomShape shape) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return ID; }

        @Override
        public void windup(ServerPlayer player, long now) {
            int age = (int) (now - dueAt + FrostflakeBloomEffects.DURATION_TICKS);
            FrostflakeBloomEffects.step(player.serverLevel(), shape, age);
        }

        @Override public void resolve(ServerPlayer player) {}

    }

    private static final class Shot {
        final ServerPlayer owner;
        final Component weapon;
        final boolean full;
        final boolean frostflake;
        final float directDamage;
        final float bloomDamage;
        final long expires;
        boolean particleRolled;

        Shot(ServerPlayer owner, Component weapon, boolean full, boolean frostflake, float directDamage, float bloomDamage, long expires) {
            this.owner = owner;
            this.weapon = weapon;
            this.full = full;
            this.frostflake = frostflake;
            this.directDamage = directDamage;
            this.bloomDamage = bloomDamage;
            this.expires = expires;
        }
    }
}
