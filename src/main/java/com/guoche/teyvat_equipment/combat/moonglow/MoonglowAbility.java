package com.guoche.teyvat_equipment.combat.moonglow;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.BakeKurage;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MoonglowAbility implements WeaponAbility {
    private static final int PULSE_INTERVAL = 40;
    private static final int PULSE_COUNT = 6;
    private static final int ROBE_INTERVAL = 20;
    private static final int ROBE_USES = 10;
    private static final AttributeModifier RESISTANCE = new AttributeModifier(
            TeyvatEquipment.id("moonglow_robe"), .5, AttributeModifier.Operation.ADD_VALUE);

    private final MoonglowTuning tuning;
    private final AbilitySessions<Session> sessions = new AbilitySessions<>(Session::new);

    public MoonglowAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(MoonglowTuning.CODEC);
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        Session session = sessions.getOrCreate(owner);
        var snapshot = Snapshot.capture(owner, stack);
        long now = owner.level().getGameTime();
        Vec3 origin = owner.position();
        if (burst) {
            damageArea(owner, snapshot, origin, tuning.burst());
            session.clearRobe();
            var attribute = owner.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            attribute.addTransientModifier(RESISTANCE);
            session.robe = new Robe(stack, owner.getInventory().selected, snapshot, attribute, now);
            if (session.jelly != null) session.jelly.entity.setEnhanced(true);
            MoonglowVisuals.burst(owner);
            return;
        }

        var entity = EquipmentRegistries.BAKE_KURAGE.get().create(owner.serverLevel());
        if (entity == null) return;
        entity.setPos(origin.add(0, 1.35, 0));
        if (!owner.serverLevel().addFreshEntity(entity)) return;
        session.clearJelly();
        entity.setEnhanced(session.robe != null && session.robe.active(owner, now));
        session.jelly = new Jelly(entity, origin, snapshot, now + PULSE_INTERVAL);
        MoonglowVisuals.summon(owner.serverLevel(), origin);
    }

    @Override
    public void onCatalystWave(ServerPlayer player, ItemStack stack, List<LivingEntity> hits) {
        Session session = sessions.get(player);
        if (session == null || session.robe == null || hits.isEmpty()) return;
        long now = player.level().getGameTime();
        Robe robe = session.robe;
        if (!robe.active(player, now) || robe.remaining == 0 || now < robe.nextWave) return;
        robe.remaining--;
        robe.nextWave = now + ROBE_INTERVAL;
        for (var target : hits) {
            SkillDamage.hit(player, target, robe.snapshot.name, robe.snapshot.amount(tuning.wave()));
        }
        healArea(player, player.position(), 6, robe.snapshot.amount(tuning.waveHeal()), true);
        MoonglowVisuals.wave(player);
    }

    @Override
    public void tick(ServerLevel level) {
        sessions.tick(level, (owner, session) -> {
            long now = level.getGameTime();
            if (session.robe != null && !session.robe.active(owner, now)) session.clearRobe();
            if (session.robe != null && now % 4 == 0) MoonglowVisuals.robe(owner);
            Jelly jelly = session.jelly;
            if (jelly != null) {
                if (!jelly.entity.isAlive()) session.clearJelly();
                else if (now >= jelly.nextPulse) {
                    pulse(owner, jelly, session.robe);
                    if (--jelly.remaining == 0) session.clearJelly();
                    else jelly.nextPulse += PULSE_INTERVAL;
                }
            }
            return session.robe == null && session.jelly == null;
        });
    }

    private void pulse(ServerPlayer owner, Jelly jelly, Robe robe) {
        var first = damageArea(owner, jelly.snapshot, jelly.origin, tuning.pulse());
        if (first != null && !jelly.generatedParticles) {
            jelly.generatedParticles = true;
            ElementalParticle.spawn(owner, first.position().add(0, first.getBbHeight() * .5, 0), 3);
        }
        if (robe != null) damageArea(owner, robe.snapshot, jelly.origin, tuning.enhancedPulse());
        healArea(owner, jelly.origin, 4, jelly.snapshot.amount(tuning.heal()), false);
        jelly.entity.pulse();
        MoonglowVisuals.pulse(owner.serverLevel(), jelly.origin, robe != null);
    }

    private static LivingEntity damageArea(ServerPlayer owner, Snapshot snapshot, Vec3 origin, List<Double> scale) {
        var level = owner.serverLevel();
        var bounds = new AABB(origin, origin).inflate(4, 3, 4);
        LivingEntity first = null;
        for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds, entity ->
                !(entity instanceof BakeKurage) && SkillTargets.validTarget(owner, entity)
                        && inside(origin, entity, 4)
                        && level.clip(new ClipContext(origin.add(0, 1, 0), entity.getBoundingBox().getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS)) {
            if (SkillDamage.hit(owner, target, snapshot.name, snapshot.amount(scale)) && first == null) first = target;
        }
        return first;
    }

    private static boolean inside(Vec3 origin, LivingEntity target, double radius) {
        Vec3 delta = target.position().subtract(origin);
        return Math.abs(delta.y) <= 3 && delta.horizontalDistanceSqr() <= radius * radius;
    }

    private static void healArea(ServerPlayer owner, Vec3 origin, double radius, float amount, boolean sendWater) {
        var level = owner.serverLevel();
        for (ServerPlayer ally : level.players()) {
            if (!ally.isAlive() || ally.isSpectator() || !(ally == owner || owner.isAlliedTo(ally))
                    || !inside(origin, ally, radius) || ally.getHealth() >= ally.getMaxHealth()) continue;
            float before = ally.getHealth();
            ally.heal(amount);
            if (ally.getHealth() > before) {
                level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.2, ally.getZ(), 1, .2, .2, .2, 0);
                if (sendWater) MoonglowVisuals.healTrail(level, owner, ally);
            }
        }
    }

    @Override public void ownerLeft(UUID owner) { sessions.ownerLeft(owner); }
    @Override public void unload(ServerLevel level) { sessions.unload(level); }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        var growth = WeaponGrowth.read(stack);
        LegacySkillText.append(stack, lines, Map.of(
                "pulse", WeaponText.percent(MoonglowTuning.ratio(tuning.pulse(), growth)),
                "heal", WeaponText.percent(MoonglowTuning.ratio(tuning.heal(), growth)),
                "q0", WeaponText.percent(MoonglowTuning.ratio(tuning.burst(), growth)),
                "normal", WeaponText.percent(MoonglowTuning.ratio(tuning.wave(), growth)),
                "attackheal", WeaponText.percent(MoonglowTuning.ratio(tuning.waveHeal(), growth)),
                "jelly", WeaponText.percent(MoonglowTuning.ratio(tuning.enhancedPulse(), growth))));
    }

    private record Snapshot(Component name, double attack, WeaponGrowth growth) {
        static Snapshot capture(ServerPlayer owner, ItemStack stack) {
            return new Snapshot(stack.getHoverName().copy(), owner.getAttributeValue(Attributes.ATTACK_DAMAGE), WeaponGrowth.read(stack));
        }

        float amount(List<Double> scale) { return (float) (attack * MoonglowTuning.ratio(scale, growth)); }
    }

    private static final class Jelly {
        final BakeKurage entity;
        final Vec3 origin;
        final Snapshot snapshot;
        int remaining = PULSE_COUNT;
        long nextPulse;
        boolean generatedParticles;

        Jelly(BakeKurage entity, Vec3 origin, Snapshot snapshot, long nextPulse) {
            this.entity = entity;
            this.origin = origin;
            this.snapshot = snapshot;
            this.nextPulse = nextPulse;
        }
    }

    private static final class Robe {
        final ItemStack weapon;
        final int slot;
        final Snapshot snapshot;
        final AttributeInstance attribute;
        final long expires;
        long nextWave;
        int remaining = ROBE_USES;

        Robe(ItemStack weapon, int slot, Snapshot snapshot, AttributeInstance attribute, long now) {
            this.weapon = weapon;
            this.slot = slot;
            this.snapshot = snapshot;
            this.attribute = attribute;
            this.expires = now + ROBE_INTERVAL * ROBE_USES;
        }

        boolean active(ServerPlayer owner, long now) {
            return now < expires && owner.getMainHandItem() == weapon && owner.getInventory().selected == slot;
        }
    }

    private static final class Session implements AbilitySessions.Session {
        Jelly jelly;
        Robe robe;

        void clearJelly() {
            if (jelly == null) return;
            jelly.entity.discard();
            jelly = null;
        }

        void clearRobe() {
            if (robe == null) return;
            robe.attribute.removeModifier(RESISTANCE.id());
            robe = null;
            if (jelly != null) jelly.entity.setEnhanced(false);
        }

        @Override public void discard() {
            clearJelly();
            clearRobe();
        }
    }
}
