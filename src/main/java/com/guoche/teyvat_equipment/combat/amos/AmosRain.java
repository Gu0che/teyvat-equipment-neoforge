package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.entity.IcePearl;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class AmosRain {
    private static final ResourceLocation ID = WeaponDefinitions.AMOS_BOW;
    private static final int WINDUP = 20;
    private static final int ICICLE_INTERVAL = 10;
    private static final int ICICLE_FLIGHT = 6;
    private final AmosTuning tuning;
    private IcePearl risingPearl;
    private Field field;

    AmosRain(AmosTuning tuning) {
        this.tuning = tuning;
    }

    void cast(ServerPlayer owner, Vec3 origin, Component name, float damage, long now) {
        discard();
        Vec3 pearlStart = owner.getEyePosition().add(owner.getLookAngle().scale(.8)).add(0, -.35, 0);
        var pearl = new IcePearl(EquipmentRegistries.ICE_PEARL.get(), owner.serverLevel());
        pearl.setPos(pearlStart);
        owner.serverLevel().addFreshEntity(pearl);
        risingPearl = pearl;
        CombatRuntime.schedule(owner.serverLevel(), new BurstStart(owner.getUUID(), now + WINDUP,
                origin, pearlStart, name, damage));
        AmosVisuals.sound(owner.serverLevel(), origin, SoundEvents.AMETHYST_BLOCK_RESONATE);
    }

    void tick(ServerPlayer owner, long now) {
        if (field != null && !tickField(owner, field, now)) discard();
    }

    boolean idle() {
        return field == null && risingPearl == null;
    }

    void discard() {
        if (risingPearl != null) {
            risingPearl.discard();
            risingPearl = null;
        }
        if (field != null) {
            if (field.pearl != null) field.pearl.discard();
            field = null;
        }
    }

    private boolean tickField(ServerPlayer owner, Field field, long now) {
        long age = now - field.started;
        var level = owner.serverLevel();
        if (age > tuning.fieldDuration()) return false;
        if (age % 5 == 0) {
            AmosVisuals.fieldBoundary(level, field.origin, tuning.fieldRadius(), (int) age);
            AmosVisuals.snowfall(level, field.origin, tuning.fieldRadius(), (int) age);
        }
        if (age % ICICLE_INTERVAL == ICICLE_INTERVAL - ICICLE_FLIGHT && age + ICICLE_FLIGHT <= tuning.fieldDuration()) {
            var enemy = AmosArea.targets(owner, field.origin, tuning.fieldRadius()).stream()
                    .filter(target -> field.ready.getOrDefault(target.getUUID(), 0L) <= now)
                    .min(Comparator.comparingLong(target -> field.ready.getOrDefault(target.getUUID(), 0L))).orElse(null);
            if (enemy != null) field.ready.put(enemy.getUUID(), now + 30);
            double angle = age * 2.39996;
            double radius = tuning.fieldRadius() * .6;
            Vec3 point = enemy == null ? field.origin.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius) : enemy.position();
            Vec3 launch = point.add(0, 5, 0);
            var collision = level.clip(new ClipContext(launch, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            field.icicle = new Icicle(launch, collision.getType() == HitResult.Type.MISS ? point : collision.getLocation(),
                    now + ICICLE_FLIGHT, enemy != null);
        }
        var ice = field.icicle;
        if (ice != null) {
            if (now < ice.lands) {
                AmosVisuals.icicle(level, ice.launch.lerp(ice.impact, 1 - (ice.lands - now) / (double) ICICLE_FLIGHT));
            } else {
                field.icicle = null;
                if (ice.damaging) AmosArea.damage(owner, ice.impact, tuning.icicleRadius(), field.weapon, field.damage, false);
                AmosVisuals.iceImpact(level, ice.impact, tuning.icicleRadius());
            }
        }
        return age < tuning.fieldDuration();
    }

    private final class BurstStart implements ScheduledEffect {
        private final UUID owner;
        private final long dueAt;
        private final Vec3 origin;
        private final Vec3 pearlStart;
        private final Component weapon;
        private final float damage;

        BurstStart(UUID owner, long dueAt, Vec3 origin, Vec3 pearlStart, Component weapon, float damage) {
            this.owner = owner;
            this.dueAt = dueAt;
            this.origin = origin;
            this.pearlStart = pearlStart;
            this.weapon = weapon;
            this.damage = damage;
        }

        @Override public UUID owner() { return owner; }
        @Override public long dueAt() { return dueAt; }
        @Override public ResourceLocation ability() { return ID; }

        @Override
        public void windup(ServerPlayer player, long now) {
            var pearl = risingPearl;
            if (pearl != null && !pearl.isRemoved()) {
                double progress = Math.clamp(1 - (dueAt - now) / (double) WINDUP, 0, 1);
                double eased = progress * progress * (3 - 2 * progress);
                pearl.setPos(pearlStart.lerp(origin.add(0, 5, 0), eased));
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            var pearl = risingPearl;
            risingPearl = null;
            if (pearl != null) pearl.setPos(origin.add(0, 5, 0));
            field = new Field(origin, PlayerCombatState.now(player), weapon, damage, pearl);
            AmosVisuals.sound(player.serverLevel(), origin, SoundEvents.AMETHYST_BLOCK_CHIME);
        }
    }

    private record Icicle(Vec3 launch, Vec3 impact, long lands, boolean damaging) {}

    private static final class Field {
        final Vec3 origin;
        final long started;
        final Component weapon;
        final float damage;
        final IcePearl pearl;
        final Map<UUID, Long> ready = new HashMap<>();
        Icicle icicle;

        Field(Vec3 origin, long started, Component weapon, float damage, IcePearl pearl) {
            this.origin = origin;
            this.started = started;
            this.pearl = pearl;
            this.weapon = weapon;
            this.damage = damage;
        }
    }

}
