package com.guoche.teyvat_equipment.combat.catalyst;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.EnergyHarvest;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.entity.BakeKurage;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class CatalystWave {
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, TeyvatEquipment.id("catalyst_wave"));
    private static final double RANGE = 4;
    private static final double HALF_WIDTH = .5;
    private static final Vector3f COLOR = new Vector3f(1F, 241 / 255F, 176 / 255F);
    private static final DustParticleOptions WAVE = new DustParticleOptions(COLOR, .8F);
    private static final Vector3f HYDRO_COLOR = new Vector3f(.29F, .75F, 1F);
    private static final DustParticleOptions HYDRO_WAVE = new DustParticleOptions(HYDRO_COLOR, .8F);
    private static final DustParticleOptions HYDRO_CHARGING = new DustParticleOptions(HYDRO_COLOR, .65F);
    private static final DustParticleOptions HYDRO_FULL = new DustParticleOptions(HYDRO_COLOR, 1F);
    private static final DustParticleOptions CHARGING = new DustParticleOptions(COLOR, .65F);
    private static final DustParticleOptions FULL = new DustParticleOptions(COLOR, 1F);

    private CatalystWave() {}

    static void fire(ServerPlayer player, ItemStack weapon, boolean charged) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 end = clip(player, start, start.add(player.getLookAngle().scale(charged ? RANGE * 2 : RANGE))).getLocation();
        float attack = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * (charged ? 1.5 : 1));
        var source = player.damageSources().source(TYPE, player);
        var definition = SkillWeapon.definition(weapon);
        var bonus = definition.attackDamageBonus();
        double extraDamage = bonus == null ? 0 : bonus.atRank(WeaponGrowth.read(weapon).refinement());
        boolean hydro = isHydro(weapon);
        var hits = new ArrayList<LivingEntity>();
        if (attack > 0 && start.distanceToSqr(end) > 1.0E-6) {
            for (var target : targets(player, start, end, HALF_WIDTH)) {
                float damage = bonus != null && bonus.condition().matches(player, target)
                        ? (float) (attack * (1 + extraDamage)) : attack;
                if (target.hurt(source, damage)) hits.add(target);
            }
        }
        if (!hits.isEmpty()) {
            if (hydro || !definition.particleHealRatios().isEmpty()) EnergyHarvest.onChargedAttackHit(player, hits.getFirst());
            var ability = CombatRuntime.ability(weapon);
            if (ability != null) ability.onCatalystWave(player, weapon, hits);
        }
        rings(level, start, end, hydro ? HYDRO_WAVE : WAVE);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS, charged ? .3F : .18F, charged ? 1.2F : 1.7F);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
    }

    public static List<LivingEntity> targets(ServerPlayer player, Vec3 start, Vec3 end, double width) {
        if (start.distanceToSqr(end) <= 1.0E-6) return List.of();
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(width),
                        target -> canHit(player, target) && intersects(player, target, start, end, width)).stream()
                .sorted(Comparator.comparingDouble(target -> target.distanceToSqr(start))).limit(64).toList();
    }

    private static boolean canHit(ServerPlayer owner, LivingEntity target) {
        return !(target instanceof BakeKurage) && SkillTargets.validTarget(owner, target)
                && (!(target instanceof Player player) || !player.isCreative())
                && (!(target instanceof TamableAnimal pet) || pet.getOwner() == null || !owner.isAlliedTo(pet.getOwner()));
    }

    private static boolean intersects(ServerPlayer player, LivingEntity target, Vec3 start, Vec3 end, double width) {
        var box = target.getBoundingBox().inflate(width);
        var contact = box.contains(start) ? start : box.clip(start, end).orElse(null);
        return contact != null && clip(player, start, contact).getType() == HitResult.Type.MISS;
    }

    private static HitResult clip(ServerPlayer player, Vec3 start, Vec3 end) {
        return player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private static boolean isHydro(ItemStack weapon) {
        var id = BuiltInRegistries.ITEM.getKey(weapon.getItem());
        return id.equals(WeaponDefinitions.TOME) || id.equals(WeaponDefinitions.MOONGLOW);
    }

    static void chargeParticles(ServerPlayer player, ItemStack weapon, boolean full) {
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(.65)).add(0, -.35, 0);
        var particle = isHydro(weapon) ? (full ? HYDRO_FULL : HYDRO_CHARGING) : (full ? FULL : CHARGING);
        player.serverLevel().sendParticles(particle, at.x, at.y, at.z, full ? 4 : 2, .12, .12, .12, 0);
        if (full) player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .45F, 1.5F);
    }

    private static void rings(ServerLevel level, Vec3 start, Vec3 end, DustParticleOptions wave) {
        Vec3 path = end.subtract(start);
        double length = path.length();
        if (length < .01) return;
        Vec3 direction = path.normalize();
        Vec3 side = direction.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < .001) side = direction.cross(new Vec3(1, 0, 0));
        side = side.normalize();
        Vec3 up = side.cross(direction).normalize();
        for (int ring = 1; ring <= Math.ceil(length / .4); ring++) {
            double distance = Math.min(length, ring * .4);
            double radius = .14 + .045 * distance;
            Vec3 center = start.add(direction.scale(distance));
            for (int sample = 0; sample < 8; sample++) {
                double angle = sample * Math.PI / 4;
                Vec3 at = center.add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                level.sendParticles(wave, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }
}
