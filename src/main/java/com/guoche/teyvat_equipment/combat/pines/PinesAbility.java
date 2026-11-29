package com.guoche.teyvat_equipment.combat.pines;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.PinesSword;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.network.SkillPoseNetwork;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.guoche.teyvat_equipment.state.PinesDisplay;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PinesAbility implements WeaponAbility {
    private static final int HEART_DURATION = 240;
    private static final int MARK_DURATION = 120;
    private static final int WINDUP = 20;
    private static final int LIGHTFALL_DURATION = 140;
    static final double BLAST_RADIUS = 8;
    private static final ResourceLocation RESISTANCE = TeyvatEquipment.id("pines_resistance");
    private final PinesTuning tuning;
    private final AbilitySessions<Session> sessions = new AbilitySessions<>(Session::new);

    public PinesAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(PinesTuning.CODEC.fieldOf("pines_multipliers").codec());
    }

    @Override public int holdTicks() { return 12; }
    @Override public int heldSkillCooldown() { return 200; }
    @Override public boolean predictsUseSwing(boolean sneaking, boolean grounded) { return false; }
    @Override public void castHeld(ServerPlayer owner, ItemStack stack) { skill(owner, stack, true); }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        if (burst) {
            SkillPoseNetwork.claymoreSkill(owner, true);
            if (owner.getUseItem() == stack) owner.stopUsingItem();
            long now = PlayerCombatState.now(owner);
            PinesVisuals.beginBurst(owner.serverLevel(), owner.position());
            CombatRuntime.schedule(owner.serverLevel(), new BurstStart(owner.getUUID(), now + WINDUP, snapshot(owner, stack)));
        } else {
            skill(owner, stack, false);
        }
    }

    private void skill(ServerPlayer owner, ItemStack stack, boolean held) {
        SkillPoseNetwork.claymoreSkill(owner, false);
        var cast = snapshot(owner, stack);
        var state = sessions.getOrCreate(owner);
        var level = owner.serverLevel();
        long now = PlayerCombatState.now(owner);
        expireHearts(state, now);
        if (state.heartWeapon != stack) state.hearts = 0;
        state.heartWeapon = stack;
        Vec3 origin = owner.position();
        Vec3 direction = Vec3.directionFromRotation(0, owner.getYRot());
        double radius = held ? 5 : 4.5;
        var targets = targets(owner, origin, radius, target -> held || target.position().subtract(origin)
                .multiply(1, 0, 1).normalize().dot(direction) >= .5);
        var hits = new ArrayList<Hit>();
        for (var target : targets) {
            Vec3 at = target.position();
            if (hit(owner, state, cast, target, held ? cast.hold : cast.tap)) hits.add(new Hit(target, at));
        }
        PinesVisuals.slash(level, origin, direction, radius, held);
        CombatRuntime.schedule(level, new PinesScheduledEffects.Slash(owner.getUUID(), now + 6, origin, direction, radius, held));
        if (!hits.isEmpty()) {
            ElementalParticle.spawn(owner, hits.getFirst().position.add(0, .5, 0), 3);
            gain(owner, state, stack, now);
        }
        if (held) {
            if (state.markWeapon != stack) state.marks.clear();
            state.markWeapon = stack;
            for (var hit : hits) if (hit.target.isAlive()) state.marks.put(hit.target.getUUID(), now + MARK_DURATION);
            if (!hits.isEmpty()) {
                for (int i = 0; i < state.hearts; i++) {
                    Vec3 impact = hits.get(i % hits.size()).position;
                    var sword = PinesSword.ice(owner, impact, i == 0 ? -1 : 1, 48);
                    CombatRuntime.schedule(level, new PinesScheduledEffects.IceStrike(owner.getUUID(), now + 19 + i * 4, sword, impact, cast, state));
                }
            }
            state.hearts = 0;
        } else {
            state.hearts = Math.min(2, state.hearts + hits.size());
        }
        state.heartExpires = now + HEART_DURATION;
        state.heldCooldownUntil = held ? now + heldSkillCooldown() : 0;
        state.updateResistance(owner);
        inventoryTick(owner, stack);
    }

    @Override
    public void onChargedMelee(ServerPlayer owner, LivingEntity target) {
        var state = sessions.get(owner);
        if (state != null) gain(owner, state, owner.getMainHandItem(), PlayerCombatState.now(owner));
    }

    private static void gain(ServerPlayer owner, Session state, ItemStack stack, long now) {
        var light = state.light;
        if (light == null || light.cast.weapon != stack || owner.getMainHandItem() != stack
                || now >= light.expires || now < light.nextStack || light.stacks == 10) return;
        light.nextStack = now + 10;
        light.sword.energy(++light.stacks);
        PinesVisuals.charge(owner.serverLevel(), owner.position(), light.stacks);
    }

    @Override
    public void tick(ServerLevel level) {
        sessions.tick(level, (owner, state) -> {
            long now = PlayerCombatState.now(owner);
            expireHearts(state, now);
            state.marks.values().removeIf(deadline -> deadline <= now);
            var light = state.light;
            if (light != null) {
                if (owner.getMainHandItem() != light.cast.weapon || now >= light.expires) {
                    Vec3 landing = owner.getMainHandItem() == light.cast.weapon ? light.sword.landingPosition() : null;
                    explode(owner, state, light, landing == null ? owner.position() : landing, now);
                } else {
                    long remaining = light.expires - now;
                    if (remaining == 20) PinesVisuals.gather(level, owner.position());
                    if (remaining % 20 == 0) PinesVisuals.countdown(level, owner.position(), (int) remaining);
                    if (remaining % 4 == 0) PinesVisuals.aura(level, light.sword.position(), light.sword.animationTime(0));
                    Vec3 landing = light.sword.landingPosition();
                    if (remaining <= 20 && remaining % 5 == 0 && landing != null) {
                        PinesVisuals.blastBoundary(level, landing, BLAST_RADIUS, (int) (20 - remaining) / 5);
                    }
                }
            }
            state.updateResistance(owner);
            return state.hearts == 0 && state.light == null && state.marks.isEmpty() && now >= state.heldCooldownUntil;
        });
    }

    @Override
    public void inventoryTick(ServerPlayer owner, ItemStack stack) {
        var state = sessions.get(owner);
        long now = PlayerCombatState.now(owner);
        var view = state == null ? PinesDisplay.EMPTY : new PinesDisplay(
                state.heartWeapon == stack && now < state.heartExpires ? state.hearts : 0,
                state.light != null && state.light.cast.weapon == stack ? state.light.stacks : -1,
                now < state.heldCooldownUntil ? heldSkillCooldown() : 0);
        var component = EquipmentRegistries.PINES_DISPLAY.get();
        if (!view.equals(stack.getOrDefault(component, PinesDisplay.EMPTY))) {
            if (view.equals(PinesDisplay.EMPTY)) stack.remove(component);
            else stack.set(component, view);
        }
    }

    private void explode(ServerPlayer owner, Session state, Lightfall light, Vec3 at, long now) {
        state.light = null;
        light.sword.discard();
        damageArea(owner, state, light.cast, at, BLAST_RADIUS, light.cast.blast + light.stacks * light.cast.stack);
        PinesVisuals.explode(owner.serverLevel(), at, BLAST_RADIUS, light.stacks);
        CombatRuntime.schedule(owner.serverLevel(), new PinesScheduledEffects.BlastWaves(owner.getUUID(), now + 12, at));
    }

    private static void expireHearts(Session state, long now) {
        if (now >= state.heartExpires) state.hearts = 0;
    }

    @Override
    public float incomingDamage(ServerPlayer owner, DamageSource source, float amount) {
        var state = sessions.get(owner);
        if (state == null || state.heartWeapon != owner.getMainHandItem() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        expireHearts(state, PlayerCombatState.now(owner));
        return amount * (1 - .05F * state.hearts);
    }

    @Override
    public float meleeDamage(ServerPlayer owner, ItemStack weapon, LivingEntity target, float amount) {
        var state = sessions.get(owner);
        return state == null ? amount : amount * markMultiplier(owner, state, weapon, target);
    }

    private static float markMultiplier(ServerPlayer owner, Session state, ItemStack weapon, LivingEntity target) {
        return state.markWeapon == weapon && state.marks.getOrDefault(target.getUUID(), 0L) > PlayerCombatState.now(owner) ? 1.1F : 1;
    }

    private static boolean hit(ServerPlayer owner, Session state, Cast cast, LivingEntity target, float amount) {
        return SkillDamage.hit(owner, target, cast.name, amount * markMultiplier(owner, state, cast.weapon, target));
    }

    static void damageArea(ServerPlayer owner, Session state, Cast cast, Vec3 at, double radius, float amount) {
        for (var target : targets(owner, at, radius, ignored -> true)) hit(owner, state, cast, target, amount);
    }

    private static List<LivingEntity> targets(ServerPlayer owner, Vec3 at, double radius, Predicate<LivingEntity> shape) {
        var level = owner.serverLevel();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, 3, radius), target ->
                SkillTargets.validTarget(owner, target) && Math.abs(target.getY() - at.y) <= 3
                        && target.position().subtract(at).horizontalDistanceSqr() <= radius * radius && shape.test(target)
                        && level.clip(new ClipContext(at.add(0, 1, 0), target.getBoundingBox().getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS);
    }

    private Cast snapshot(ServerPlayer owner, ItemStack weapon) {
        var growth = WeaponGrowth.read(weapon);
        float attack = (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return new Cast(weapon, weapon.getHoverName().copy(), attack * (float) tuning.tap().ratio(growth), attack * (float) tuning.hold().ratio(growth),
                attack * (float) tuning.blade().ratio(growth), attack * (float) tuning.burst().ratio(growth), attack * (float) tuning.blast().ratio(growth), attack * (float) tuning.stack().ratio(growth));
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        var growth = WeaponGrowth.read(stack);
        LegacySkillText.append(stack, lines, Map.of(
                "tap", WeaponText.percent((float) tuning.tap().ratio(growth)),
                "hold", WeaponText.percent((float) tuning.hold().ratio(growth)),
                "blade", WeaponText.percent((float) tuning.blade().ratio(growth)),
                "q0", WeaponText.percent((float) tuning.burst().ratio(growth)),
                "blast", WeaponText.percent((float) tuning.blast().ratio(growth)),
                "stack", WeaponText.percent((float) tuning.stack().ratio(growth))));
    }

    @Override public void ownerLeft(UUID owner) { sessions.ownerLeft(owner); }
    @Override public void unload(ServerLevel level) { sessions.unload(level); }

    private record Hit(LivingEntity target, Vec3 position) {}
    record Cast(ItemStack weapon, Component name, float tap, float hold, float blade, float burst, float blast, float stack) {}

    private static final class Lightfall {
        final Cast cast;
        final PinesSword sword;
        final long expires;
        int stacks;
        long nextStack;

        Lightfall(Cast cast, PinesSword sword, long expires) {
            this.cast = cast;
            this.sword = sword;
            this.expires = expires;
        }
    }

    static final class Session implements AbilitySessions.Session {
        final Map<UUID, Long> marks = new HashMap<>();
        int hearts;
        ItemStack heartWeapon;
        ItemStack markWeapon;
        long heartExpires;
        long heldCooldownUntil;
        Lightfall light;
        AttributeInstance resistance;

        void updateResistance(ServerPlayer owner) {
            var held = owner.getMainHandItem();
            boolean active = hearts > 0 && held == heartWeapon || light != null && held == light.cast.weapon;
            if (active && resistance == null) {
                resistance = owner.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                resistance.addTransientModifier(new AttributeModifier(RESISTANCE, .5, AttributeModifier.Operation.ADD_VALUE));
            } else if (!active) clearResistance();
        }

        private void clearResistance() {
            if (resistance == null) return;
            resistance.removeModifier(RESISTANCE);
            resistance = null;
        }

        @Override
        public void discard() {
            clearResistance();
            if (light != null) light.sword.discard();
        }
    }

    private final class BurstStart implements PinesScheduledEffects.Effect {
        private final UUID owner;
        private final long dueAt;
        private final Cast cast;
        BurstStart(UUID owner, long dueAt, Cast cast) {
            this.owner = owner;
            this.dueAt = dueAt;
            this.cast = cast;
        }
        @Override public UUID owner() { return owner; }
        @Override public long dueAt() { return dueAt; }
        @Override public void windup(ServerPlayer player, long now) {
            int age = (int) (now - dueAt + WINDUP);
            if (age > 0 && age % 2 == 0) PinesVisuals.burstWindup(player.serverLevel(), player.position(), age);
        }
        @Override public void resolve(ServerPlayer player) {
            var state = sessions.getOrCreate(player);
            damageArea(player, state, cast, player.position(), 4, cast.burst);
            var sword = PinesSword.light(player, LIGHTFALL_DURATION);
            state.light = new Lightfall(cast, sword, dueAt + LIGHTFALL_DURATION);
            state.updateResistance(player);
            PinesVisuals.form(player.serverLevel(), player.position());
        }
    }
}
