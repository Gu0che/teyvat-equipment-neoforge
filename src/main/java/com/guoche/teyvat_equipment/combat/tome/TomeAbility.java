package com.guoche.teyvat_equipment.combat.tome;

import com.guoche.teyvat_equipment.combat.catalyst.CatalystCombat;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.SourcewaterDroplet;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class TomeAbility implements WeaponAbility {
    private final TomeTuning tuning;
    private final AbilitySessions<Drops> sessions = new AbilitySessions<>(Drops::new);

    public TomeAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(TomeTuning.CODEC);
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack weapon, boolean burst) {
        CatalystCombat.cancelDraw(owner);
        var cast = Snapshot.capture(owner, weapon);
        var level = owner.serverLevel();
        if (burst) {
            Vec3 origin = owner.position();
            Vec3 look = horizontal(owner);
            Vec3 side = new Vec3(look.z, 0, -look.x).scale(2);
            Vec3 center = origin.add(look.scale(5));
            TomeSkillEffects.smallColumns(level, origin, 5);
            TomeSkillEffects.rain(level, origin, 5, 0);
            sound(level, origin, SoundEvents.TRIDENT_THUNDER.value(), .5F, .85F);
            sound(level, origin, SoundEvents.PLAYER_ATTACK_STRONG, .8F, .65F);
            area(owner, cast, origin, 5, tuning.burst());
            long now = PlayerCombatState.now(owner);
            CombatRuntime.schedule(level, new Waterfalls(owner.getUUID(), now + 12, center, side, cast));
            CombatRuntime.schedule(level, new Rain(owner.getUUID(), now + 20, origin));
        } else {
            Vec3 point = aim(owner, 8);
            impact(owner, point, 3, 6, .55);
            var hits = area(owner, cast, point, 3, tuning.skill());
            if (!hits.isEmpty()) {
                addDrops(owner, cast, point);
                ElementalParticle.spawn(owner, hits.getFirst().position().add(0, .5, 0), 3);
            }
        }
    }

    public TomeChannel beginCharge(ServerPlayer owner, ItemStack weapon) {
        return new TomeChannel(this, tuning, Snapshot.capture(owner, weapon), owner);
    }

    int absorb(ServerPlayer owner, int limit) {
        var session = sessions.get(owner);
        if (session == null || limit <= 0) return 0;
        int absorbed = 0;
        for (var it = session.active.iterator(); it.hasNext() && absorbed < limit;) {
            var drop = it.next();
            if (drop.weapon != owner.getMainHandItem() || drop.expires <= owner.level().getGameTime()
                    || drop.entity.isRemoved() || owner.distanceToSqr(drop.entity) > 100) continue;
            it.remove();
            absorbed++;
            owner.heal(drop.heal);
            drop.entity.absorb(owner);
        }
        return absorbed;
    }

    private void addDrops(ServerPlayer owner, Snapshot cast, Vec3 center) {
        var session = sessions.getOrCreate(owner);
        var level = owner.serverLevel();
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.TAU / 3;
            var drop = EquipmentRegistries.SOURCEWATER_DROPLET.get().create(level);
            if (drop == null) continue;
            drop.setPos(center.add(Math.cos(angle) * .7, .2, Math.sin(angle) * .7));
            drop.refresh();
            if (!level.addFreshEntity(drop)) continue;
            if (session.active.size() == 9) session.active.removeFirst().entity.discard();
            session.active.add(new Drop(drop, cast.weapon(), level.getGameTime() + 160, cast.amount(tuning.heal())));
        }
    }

    @Override
    public void tick(ServerLevel level) {
        sessions.tick(level, (owner, drops) -> {
            drops.active.removeIf(drop -> {
                if (drop.entity.isRemoved() || drop.expires <= level.getGameTime()) {
                    drop.entity.discard();
                    return true;
                }
                drop.entity.refresh();
                return false;
            });
            return drops.active.isEmpty();
        });
    }

    @Override public void ownerLeft(UUID owner) { sessions.ownerLeft(owner); }
    @Override public void unload(ServerLevel level) { sessions.unload(level); }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        var growth = WeaponGrowth.read(stack);
        LegacySkillText.append(stack, lines, Map.ofEntries(
                Map.entry("e0", WeaponText.percent(TomeTuning.ratio(tuning.skill(), growth))),
                Map.entry("q0", WeaponText.percent(TomeTuning.ratio(tuning.burst(), growth))),
                Map.entry("waterfall", WeaponText.percent(TomeTuning.ratio(tuning.waterfall(), growth))),
                Map.entry("drop", WeaponText.percent(TomeTuning.ratio(tuning.heal(), growth))),
                Map.entry("charged", WeaponText.percent(TomeTuning.ratio(tuning.beam(), growth))),
                Map.entry("chargedChargeTime", WeaponText.seconds(tuning.chargeTicks())),
                Map.entry("chargedDuration", WeaponText.seconds(tuning.beamTicks())),
                Map.entry("chargedInterval", WeaponText.seconds(tuning.hitInterval())),
                Map.entry("chargedDropSeconds", "1"),
                Map.entry("chargedDropLimit", "3"),
                Map.entry("chargedRange", "12"),
                Map.entry("chargedHealthFloor", "50"),
                Map.entry("chargedHealthInterval", "0.5"),
                Map.entry("chargedHealthCost", "8")));
    }

    private static List<LivingEntity> area(ServerPlayer owner, Snapshot cast, Vec3 at, double radius, List<Double> scale) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, 3, radius),
                target -> SkillTargets.validTarget(owner, target)
                        && target.position().subtract(at).horizontalDistanceSqr() <= radius * radius
                        && Math.abs(target.getY() - at.y) <= 3
                        && clip(owner, at.add(0, 1, 0), target.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS)
                .stream().filter(target -> SkillDamage.hit(owner, target, cast.name(), cast.amount(scale))).toList();
    }

    private static Vec3 aim(ServerPlayer owner, double range) {
        Vec3 start = owner.getEyePosition();
        Vec3 end = start.add(owner.getLookAngle().scale(range));
        var block = clip(owner, start, end);
        Vec3 nearest = block.getLocation();
        LivingEntity selected = null;
        for (var target : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(start, nearest).inflate(1),
                entity -> SkillTargets.validTarget(owner, entity))) {
            var contact = target.getBoundingBox().inflate(.2).clip(start, end);
            if (contact.isPresent() && start.distanceToSqr(contact.get()) < start.distanceToSqr(nearest)) {
                nearest = contact.get();
                selected = target;
            }
        }
        if (selected != null) return selected.position();
        if (block.getType() == HitResult.Type.MISS) {
            return owner.position().add(horizontal(owner).scale(range)).add(0, .1, 0);
        }
        return block.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(.1));
    }

    static BlockHitResult clip(ServerPlayer owner, Vec3 from, Vec3 to) {
        return owner.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
    }

    private static Vec3 horizontal(ServerPlayer owner) {
        Vec3 flat = owner.getLookAngle().multiply(1, 0, 1);
        return flat.lengthSqr() < .0001 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static void impact(ServerPlayer owner, Vec3 at, double radius, double height, double width) {
        var level = owner.serverLevel();
        TomeSkillEffects.column(level, at, height, width);
        sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .35F, 1.5F);
        for (int step = 1; step <= 4; step++) {
            CombatRuntime.schedule(level, new Ripple(owner.getUUID(), PlayerCombatState.now(owner) + 2L * step, at, radius, step));
        }
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    record Snapshot(ItemStack weapon, Component name, double attack, WeaponGrowth growth) {
        static Snapshot capture(ServerPlayer owner, ItemStack stack) {
            return new Snapshot(stack, stack.getHoverName().copy(), owner.getAttributeValue(Attributes.ATTACK_DAMAGE), WeaponGrowth.read(stack));
        }

        float amount(List<Double> scale) { return (float) (attack * TomeTuning.ratio(scale, growth)); }
    }

    private record Drop(SourcewaterDroplet entity, ItemStack weapon, long expires, float heal) {}

    private static final class Drops implements AbilitySessions.Session {
        final List<Drop> active = new ArrayList<>();

        @Override public void discard() { active.forEach(drop -> drop.entity.discard()); }
    }

    private record Ripple(UUID owner, long dueAt, Vec3 at, double radius, int step) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return WeaponDefinitions.TOME; }
        @Override public void resolve(ServerPlayer player) { TomeSkillEffects.ripple(player.serverLevel(), at, radius, step); }
    }

    private record Rain(UUID owner, long dueAt, Vec3 at) implements ScheduledEffect {
        @Override public ResourceLocation ability() { return WeaponDefinitions.TOME; }
        @Override public void windup(ServerPlayer player, long now) {
            long age = now - (dueAt - 20);
            if (age > 0 && age % 2 == 0) TomeSkillEffects.rain(player.serverLevel(), at, 5, (int) age / 2);
        }
        @Override public void resolve(ServerPlayer player) { TomeSkillEffects.rain(player.serverLevel(), at, 5, 10); }
    }

    private final class Waterfalls implements ScheduledEffect {
        private final UUID owner;
        private final long dueAt;
        private final Vec3 center, side;
        private final Snapshot cast;

        Waterfalls(UUID owner, long dueAt, Vec3 center, Vec3 side, Snapshot cast) {
            this.owner = owner;
            this.dueAt = dueAt;
            this.center = center;
            this.side = side;
            this.cast = cast;
        }

        @Override public UUID owner() { return owner; }
        @Override public long dueAt() { return dueAt; }
        @Override public ResourceLocation ability() { return WeaponDefinitions.TOME; }
        @Override public void resolve(ServerPlayer player) {
            var level = player.serverLevel();
            for (Vec3 at : List.of(center.add(side), center.subtract(side))) {
                impact(player, at, 2.5, 7, .75);
                area(player, cast, at, 2.5, tuning.waterfall());
                addDrops(player, cast, at);
                sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), .5F, .8F);
                sound(level, at, SoundEvents.TRIDENT_HIT_GROUND, .85F, .7F);
            }
        }
    }
}
