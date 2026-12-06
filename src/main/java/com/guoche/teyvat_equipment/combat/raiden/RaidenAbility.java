package com.guoche.teyvat_equipment.combat.raiden;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.RaidenEffect;
import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class RaidenAbility implements WeaponAbility {
    private static final int EYE_TICKS = 240;
    private static final int DRAW_TICKS = 20;
    private static final int MAX_RESOLVE = 60;
    private static final double ALLY_RANGE_SQUARED = 36;
    private static final ResourceKey<DamageType> CATALYST_WAVE = ResourceKey.create(Registries.DAMAGE_TYPE,
            TeyvatEquipment.id("catalyst_wave"));
    private final RaidenTuning tuning;
    private final AbilitySessions<Session> sessions = new AbilitySessions<>(Session::new);

    public RaidenAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(RaidenTuning.CODEC.fieldOf("raiden_multipliers").codec());
    }

    public static boolean dreamsword(ItemStack stack, long now) {
        return stack.getOrDefault(EquipmentRegistries.DREAMSWORD_UNTIL.get(), 0L) > now;
    }

    @Override
    public boolean predictsUseSwing(boolean sneaking, boolean grounded) {
        return !sneaking;
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        long now = PlayerCombatState.now(owner);
        var state = sessions.getOrCreate(owner);
        var origin = owner.position();
        var facing = facing(owner);
        var name = stack.getHoverName().copy();
        if (burst) {
            int resolve = resolve(stack);
            stack.remove(EquipmentRegistries.RAIDEN_RESOLVE.get());
            syncRing(owner, state, now);
            state.draw = RaidenEffect.spawn(owner, 1, origin, DRAW_TICKS + 2);
            RaidenVisuals.draw(owner.serverLevel(), origin);
            var cast = new RaidenBurst.Burst(stack, name, origin, facing,
                    damage(owner, stack, tuning.q0()) * (1 + .03F * resolve), damage(owner, stack, tuning.follow()));
            CombatRuntime.schedule(owner.serverLevel(), new RaidenBurst.Draw(owner.getUUID(), now + DRAW_TICKS, state, cast));
            return;
        }

        var hits = strike(owner, name, origin, 6, damage(owner, stack, tuning.e0()),
                target -> rectangle(target, origin, facing, 0, 5, 3));
        if (!hits.isEmpty()) ElementalParticle.spawn(owner, hits.getFirst().position().add(0, .5, 0), 3);
        var members = owner.serverLevel().players().stream().filter(ally -> nearbyAlly(owner, ally))
                .map(ServerPlayer::getUUID).collect(Collectors.toUnmodifiableSet());
        state.eye = new Eye(now + EYE_TICKS, members, name, damage(owner, stack, tuning.eye()));
        syncRing(owner, state, now);
        RaidenVisuals.eye(owner.serverLevel(), origin);
    }

    @Override
    public void onDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source) {
        if (source instanceof SkillDamage
                || !(source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == attacker
                    || source.is(DamageTypes.ARROW) || source.is(CATALYST_WAVE))) return;
        coordinatedAttack(attacker, victim);
    }

    public void coordinatedAttack(ServerPlayer attacker, LivingEntity victim) {
        long now = PlayerCombatState.now(attacker);
        ServerPlayer eyeOwner = null;
        Eye strongest = null;
        for (var ally : attacker.serverLevel().players()) {
            var state = sessions.get(ally);
            var eye = state == null ? null : state.eye;
            if (eye != null && ally.isAlive() && !ally.isSpectator() && now < eye.expires && eye.hits < 12
                    && eye.members.contains(attacker.getUUID()) && (strongest == null || eye.damage > strongest.damage)) {
                strongest = eye;
                eyeOwner = ally;
            }
        }
        if (strongest == null || now < strongest.nextHit) return;
        strongest.nextHit = now + 20;
        strongest.hits++;
        strike(eyeOwner, strongest.name, victim.position(), 2, strongest.damage, ignored -> true);
        RaidenEffect.spawn(eyeOwner, 3, victim.position().add(0, 1, 0), 8);
        RaidenVisuals.joint(eyeOwner.serverLevel(), victim.position());
    }

    @Override
    public void onChargedMelee(ServerPlayer owner, LivingEntity target) {
        var state = sessions.get(owner);
        long now = PlayerCombatState.now(owner);
        if (!RaidenBurst.active(owner, state, now)) return;
        RaidenBurst.dreamSlash(owner, state, now);
        RaidenBurst.restoreEnergy(owner, state, now);
    }

    @Override
    public void onChargedSwing(ServerPlayer owner) {
        var state = sessions.get(owner);
        long now = PlayerCombatState.now(owner);
        if (RaidenBurst.active(owner, state, now)) RaidenBurst.dreamSlash(owner, state, now);
    }

    @Override
    public void onParticlePickup(ServerPlayer receiver) {
        for (var ally : receiver.serverLevel().players()) {
            if (!nearbyAlly(ally, receiver)) continue;
            var stack = carriedWeapon(ally);
            if (stack.isEmpty()) continue;
            var state = sessions.getOrCreate(ally);
            long now = PlayerCombatState.now(ally);
            if (now < state.nextParticle) continue;
            state.nextParticle = now + 60;
            gainResolve(ally, stack, state, 2, now);
        }
    }

    @Override
    public void onBurstSpent(ServerPlayer caster, ItemStack spent, int cost) {
        for (var ally : caster.serverLevel().players()) {
            if ((ally == caster && isWeapon(spent)) || !nearbyAlly(ally, caster)) continue;
            var stack = carriedWeapon(ally);
            if (!stack.isEmpty()) gainResolve(ally, stack, sessions.getOrCreate(ally), Math.max(1, cost / 5),
                    PlayerCombatState.now(ally));
        }
    }

    @Override
    public void inventoryTick(ServerPlayer owner, ItemStack stack) {
        if (resolve(stack) > 0 && carriedWeapon(owner) == stack && sessions.get(owner) == null) {
            syncRing(owner, sessions.getOrCreate(owner), PlayerCombatState.now(owner));
        }
    }

    @Override
    public void tick(ServerLevel level) {
        sessions.tick(level, (owner, state) -> {
            long now = PlayerCombatState.now(owner);
            if (state.eye != null && now >= state.eye.expires) state.eye = null;
            if (state.burst != null && !RaidenBurst.active(owner, state, now)) state.endDream();
            syncRing(owner, state, now);
            return state.eye == null && state.burst == null && state.draw == null && state.ring == null
                    && now >= state.nextParticle;
        });
    }

    @Override public void ownerLeft(UUID owner) { sessions.ownerLeft(owner); }
    @Override public void unload(ServerLevel level) { sessions.unload(level); }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        LegacySkillText.append(stack, lines, Map.of("e0", WeaponText.percent(ratio(stack, tuning.e0())),
                "eye", WeaponText.percent(ratio(stack, tuning.eye())), "q0", WeaponText.percent(ratio(stack, tuning.q0())),
                "follow", WeaponText.percent(ratio(stack, tuning.follow()))));
    }

    private static void gainResolve(ServerPlayer owner, ItemStack stack, Session state, int gain, long now) {
        int before = resolve(stack);
        int after = Math.min(MAX_RESOLVE, before + gain);
        if (after != before) stack.set(EquipmentRegistries.RAIDEN_RESOLVE.get(), after);
        syncRing(owner, state, now);
    }

    private static void syncRing(ServerPlayer owner, Session state, long now) {
        int points = resolve(carriedWeapon(owner));
        boolean activeEye = state.eye != null && now < state.eye.expires;
        if (points == 0 && !activeEye) {
            if (state.ring != null) state.ring.discard();
            state.ring = null;
            return;
        }
        if (state.ring == null || state.ring.isRemoved()) {
            state.ring = RaidenEffect.spawn(owner, 0, owner.position(), 1);
        }
        state.ring.value(points);
        state.ring.eye(activeEye);
    }

    private static int resolve(ItemStack stack) {
        return stack.getOrDefault(EquipmentRegistries.RAIDEN_RESOLVE.get(), 0);
    }

    private static ItemStack carriedWeapon(ServerPlayer owner) {
        if (isWeapon(owner.getMainHandItem())) return owner.getMainHandItem();
        if (isWeapon(owner.getOffhandItem())) return owner.getOffhandItem();
        for (int slot = 0; slot < 9; slot++) {
            var stack = owner.getInventory().getItem(slot);
            if (isWeapon(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isWeapon(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        return definition != null && WeaponDefinitions.RAIDEN.equals(definition.ability());
    }

    static boolean nearbyAlly(ServerPlayer owner, ServerPlayer other) {
        return owner.isAlive() && !owner.isSpectator() && other.isAlive() && !other.isSpectator()
                && (owner == other || owner.isAlliedTo(other) && owner.distanceToSqr(other) <= ALLY_RANGE_SQUARED
                    && owner.hasLineOfSight(other));
    }

    static Vec3 facing(ServerPlayer owner) {
        return Vec3.directionFromRotation(0, owner.getYRot());
    }

    static boolean rectangle(LivingEntity target, Vec3 origin, Vec3 facing, double back, double front, double width) {
        var delta = target.position().subtract(origin);
        double along = delta.dot(facing);
        return along >= -back && along <= front
                && delta.subtract(facing.scale(along)).horizontalDistanceSqr() <= width * width;
    }

    static List<LivingEntity> strike(ServerPlayer owner, Component name, Vec3 origin, double radius,
                                             float amount, Predicate<LivingEntity> shape) {
        var level = owner.serverLevel();
        var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(radius, 3, radius),
                target -> SkillTargets.validTarget(owner, target) && Math.abs(target.getY() - origin.y) <= 3
                        && target.position().subtract(origin).horizontalDistanceSqr() <= radius * radius && shape.test(target)
                        && level.clip(new ClipContext(origin.add(0, 1, 0), target.getBoundingBox().getCenter(),
                                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS);
        return targets.stream().filter(target -> SkillDamage.hit(owner, target, name, amount)).toList();
    }

    private float damage(ServerPlayer owner, ItemStack stack, DamageScale scale) {
        return (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * ratio(stack, scale);
    }

    private float ratio(ItemStack stack, DamageScale scale) {
        return (float) scale.ratio(WeaponGrowth.read(stack));
    }

    private static final class Eye {
        final long expires;
        final Set<UUID> members;
        final Component name;
        final float damage;
        long nextHit;
        int hits;

        Eye(long expires, Set<UUID> members, Component name, float damage) {
            this.expires = expires;
            this.members = members;
            this.name = name;
            this.damage = damage;
        }
    }

    static final class Session implements AbilitySessions.Session {
        Eye eye;
        RaidenBurst.Burst burst;
        RaidenEffect ring;
        RaidenEffect draw;
        long nextParticle;
        long until;
        long lastVisual;
        long nextSlash;
        long nextWave;
        int slashes;
        int waves;
        AttributeInstance resistance;

        void endDream() {
            if (burst != null) burst.stack().remove(EquipmentRegistries.DREAMSWORD_UNTIL.get());
            burst = null;
            if (resistance != null) {
                resistance.removeModifier(RaidenBurst.DREAM_RESISTANCE);
                resistance = null;
            }
        }

        @Override
        public void discard() {
            endDream();
            if (ring != null) ring.discard();
            if (draw != null) draw.discard();
        }
    }
}
