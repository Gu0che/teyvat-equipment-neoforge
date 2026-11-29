package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.SandroneAttackEffect;
import com.guoche.teyvat_equipment.entity.TeaChair;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class TranscendenceSkills {
    private static final int WINDUP = 20;
    private static final int BEAM_INTERVAL = 8;
    private static final int FINAL_IMPACT = 32;
    private static final double BURST_AIM_RANGE = 10;

    private TranscendenceSkills() {}

    static void skill(ServerPlayer owner, ItemStack stack, boolean empowered, TranscendenceTuning tuning) {
        TeaChair.start(owner, stack, tuning.chair());
        var level = owner.serverLevel();
        castSound(owner, false);
        TranscendenceVisuals.begin(level, owner.position().add(0, 1, 0));
        var targets = TranscendenceTargeting.area(owner, owner.position(), tuning.skills().skillTargetRange());
        if (targets.isEmpty()) return;
        Vec3 center = targets.getFirst().position();
        var cast = Snapshot.create(owner, stack);
        float damage = tuning.damage().e0().damage(cast.attack, cast.growth);
        double radius = tuning.skills().skillRadius();
        long now = level.getGameTime();
        var particles = new SkillParticles();
        new Missile(cast, now, center, radius, damage, particles).resolve(owner);
        CombatRuntime.schedule(level, new Missile(cast, now + 6, center, radius,
                (float) (damage * (empowered ? tuning.skills().secondShotMultiplier() : 1)), particles));
    }

    static void burst(ServerPlayer owner, ItemStack weapon, TranscendenceState state, TranscendenceTuning tuning) {
        long now = owner.serverLevel().getGameTime();
        var cast = Snapshot.create(owner, weapon);
        float bomb = tuning.damage().bomb().damage(cast.attack, cast.growth);
        double factor = 1 + state.tacticsAt(now) * tuning.tactics().tacticsBurstBonus();
        float beam = (float) (tuning.damage().beam().damage(cast.attack, cast.growth) * factor);
        TranscendenceVisuals.begin(owner.serverLevel(), owner.getEyePosition());
        Vec3 origin = owner.position();
        Vec3 center = TranscendenceTargeting.aim(owner, BURST_AIM_RANGE, origin, TranscendenceTargeting.forward(owner));
        CombatRuntime.schedule(owner.serverLevel(), new Windup(cast, now + WINDUP, origin, center,
                tuning.skills().burstRadius(), bomb, beam));
    }

    private static void castSound(ServerPlayer player, boolean burst) {
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, burst ? .6F : .4F, burst ? .8F : 1.2F);
    }

    private static final class SkillParticles {
        private boolean spawned;

        void spawn(ServerPlayer player, net.minecraft.world.entity.LivingEntity target) {
            if (spawned) return;
            spawned = true;
            ElementalParticle.spawn(player, target.position().add(0, target.getBbHeight() * .5, 0), 3);
        }
    }

    private record Snapshot(UUID owner, ItemStack weapon, WeaponGrowth growth, double attack) {
        static Snapshot create(ServerPlayer player, ItemStack stack) {
            return new Snapshot(player.getUUID(), stack.copy(), WeaponGrowth.read(stack), player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }

        void hit(ServerPlayer player, Vec3 center, double radius, float amount) {
            for (var target : TranscendenceTargeting.area(player, center, radius)) {
                SkillDamage.hit(player, target, weapon.getHoverName(), amount);
            }
        }
    }

    private interface Effect extends ScheduledEffect {
        Snapshot cast();

        @Override default UUID owner() { return cast().owner; }
        @Override default ResourceLocation ability() { return WeaponDefinitions.TRANSCENDENCE; }
    }

    private record Missile(Snapshot cast, long dueAt, Vec3 center, double radius, float damage,
                           SkillParticles particles) implements Effect {
        @Override
        public void resolve(ServerPlayer player) {
            TranscendenceVisuals.missile(player, TranscendenceTargeting.shoulder(player), center.add(0, 1, 0));
            for (var target : TranscendenceTargeting.area(player, center, radius)) {
                if (SkillDamage.hit(player, target, cast.weapon.getHoverName(), damage)) particles.spawn(player, target);
            }
            TranscendenceVisuals.impact(player.serverLevel(), center, 1);
        }
    }

    private record Windup(Snapshot cast, long dueAt, Vec3 origin, Vec3 center, double radius,
                          float bomb, float beam) implements Effect {
        @Override
        public void windup(ServerPlayer player, long now) {
            int age = (int) (now - dueAt + WINDUP);
            if (age % 2 == 0) TranscendenceVisuals.windup(player.serverLevel(), origin, age);
        }

        @Override
        public void resolve(ServerPlayer player) {
            castSound(player, true);
            TranscendenceVisuals.begin(player.serverLevel(), player.getEyePosition());
            var origins = List.of(center.add(-5, 8, 3), center.add(5, 9, 1), center.add(1, 8, -5));
            long now = player.serverLevel().getGameTime();
            for (int age = 2; age <= FINAL_IMPACT; age += 2) {
                CombatRuntime.schedule(player.serverLevel(), new BeamStage(cast, now + age, age, center, origins, radius, bomb, beam));
            }
        }
    }

    private record BeamStage(Snapshot cast, long dueAt, int age, Vec3 center, List<Vec3> origins, double radius,
                             float bomb, float beam) implements Effect {
        @Override
        public void resolve(ServerPlayer player) {
            var level = player.serverLevel();
            if (age == FINAL_IMPACT) {
                cast.hit(player, center, radius, beam);
                TranscendenceVisuals.burstImpact(level, center, radius);
                SandroneAttackEffect.burst(level, center.add(0, 1, 0), 24);
                for (int delay = 2; delay <= 8; delay += 2) {
                    CombatRuntime.schedule(level, new Ring(cast, level.getGameTime() + delay, center, radius, delay / 8.));
                }
                return;
            }
            if (age % BEAM_INTERVAL == 0) {
                TranscendenceVisuals.shot(level, origins.get(age / BEAM_INTERVAL - 1), center, true);
                cast.hit(player, center, radius, bomb);
            }
            for (int i = 0; i < origins.size(); i++) {
                if (age > (i + 1) * BEAM_INTERVAL) TranscendenceVisuals.retainedBeam(level, origins.get(i), center, i + 1);
            }
            if (age >= 24) TranscendenceVisuals.collapse(level, center, radius, age - 24);
        }
    }

    private record Ring(Snapshot cast, long dueAt, Vec3 center, double radius, double progress) implements Effect {
        @Override
        public void resolve(ServerPlayer player) {
            TranscendenceVisuals.shockwave(player.serverLevel(), center, radius, progress);
        }
    }
}
