package com.guoche.teyvat_equipment.combat.mistsplitter;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.guoche.teyvat_equipment.combat.definition.SkillTiming;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.MistsplitterFrost;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MistsplitterAbility implements WeaponAbility {
    public static final int FLOWER_DELAY = 20;
    private static final int BLOOM_LIFETIME = 32;
    private static final int BURST_WINDUP = 20;
    private static final int STORM_DURATION = 100;
    private static final int CUT_INTERVAL = 10;
    private static final double TRAVEL_PER_TICK = 3.0 / 20.0;
    private final MistsplitterTuning tuning;
    private final SkillTiming timing;

    public MistsplitterAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(MistsplitterTuning.CODEC.fieldOf("mistsplitter").codec());
        timing = entry.definition().timing();
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        var level = owner.serverLevel();
        var growth = WeaponGrowth.read(stack);
        var name = stack.getHoverName().copy();
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        long now = PlayerCombatState.now(owner);
        if (burst) {
            level.playSound(null, owner.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, .45F, .7F);
            MistsplitterVisuals.windup(level, owner.position(), 0, BURST_WINDUP);
            CombatRuntime.schedule(level, new StormStart(owner.getUUID(), now, now + BURST_WINDUP, name,
                    tuning.stormRadius(), tuning.cut().damage(attack, growth), tuning.bloom().damage(attack, growth)));
        } else {
            var flower = MistsplitterFrost.flower(owner, BLOOM_LIFETIME);
            level.playSound(null, flower.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .65F, .7F);
            level.playSound(null, flower.blockPosition(), SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.PLAYERS, .45F, .65F);
            CombatRuntime.schedule(level, new Flower(owner.getUUID(), now, now + FLOWER_DELAY, name, flower,
                    tuning.skillRadius(), tuning.hyouka().damage(attack, growth)));
        }
    }

    private interface Effect extends ScheduledEffect {
        @Override default ResourceLocation ability() { return WeaponDefinitions.MISTSPLITTER; }
    }

    private record Flower(UUID owner, long start, long dueAt, Component name, MistsplitterFrost visual,
                          double radius, float amount) implements Effect {
        @Override
        public void windup(ServerPlayer player, long now) {
            if (visual.isRemoved()) {
                CombatRuntime.cancel(player.serverLevel(), this);
                return;
            }
            long age = now - start;
            if (age == 6 || age == 13) {
                player.serverLevel().playSound(null, visual.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, .4F, age == 6 ? 1 : 1.4F);
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            if (visual.isRemoved()) return;
            visual.release();
            Vec3 center = visual.position();
            for (var target : targets(player, center, radius, offset -> offset.lengthSqr() <= radius * radius)) {
                if (SkillDamage.hit(player, target, name, amount)) {
                    target.push(0, .65, 0);
                    target.hurtMarked = true;
                    ElementalParticle.spawn(player, target.position().add(0, target.getBbHeight() * .5, 0), 2);
                }
            }
            MistsplitterVisuals.erupt(player.serverLevel(), center);
        }
    }

    private record StormStart(UUID owner, long start, long dueAt, Component name, double radius,
                              float cut, float bloom) implements Effect {
        @Override
        public void windup(ServerPlayer player, long now) {
            int age = (int) (now - start);
            if (age > 0 && age % 2 == 0) {
                MistsplitterVisuals.windup(player.serverLevel(), player.position(), age, BURST_WINDUP);
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            var facing = Vec3.directionFromRotation(0, player.getYRot());
            var origin = player.position().add(0, 1, 0).add(facing.scale(.6));
            var storm = MistsplitterFrost.storm(player, origin, facing, STORM_DURATION + 2);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, .8F, .65F);
            CombatRuntime.schedule(player.serverLevel(), new Storm(owner, dueAt, dueAt + STORM_DURATION,
                    name, storm, origin, facing, radius, cut, bloom));
        }
    }

    private record Storm(UUID owner, long start, long dueAt, Component name, MistsplitterFrost visual,
                         Vec3 origin, Vec3 facing, double radius, float cut, float bloom) implements Effect {
        @Override
        public void windup(ServerPlayer player, long now) {
            if (visual.isRemoved()) {
                CombatRuntime.cancel(player.serverLevel(), this);
                return;
            }
            step(player, (int) (now - start));
        }

        @Override
        public void resolve(ServerPlayer player) {
            if (visual.isRemoved()) return;
            step(player, STORM_DURATION);
            damage(player, bloom);
            MistsplitterVisuals.finalBloom(player.serverLevel(), visual);
            visual.discard();
        }

        private void step(ServerPlayer player, int age) {
            visual.setPos(origin.add(facing.scale(age * TRAVEL_PER_TICK)));
            var level = player.serverLevel();
            if (age % 20 == 1) {
                level.playSound(null, visual.blockPosition(), SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.PLAYERS, .55F, .65F);
            }
            if (age > 0 && age % CUT_INTERVAL == 0) {
                damage(player, cut);
                MistsplitterVisuals.cutSound(level, visual.blockPosition(), age);
            }
        }

        private void damage(ServerPlayer player, float amount) {
            for (var target : targets(player, visual.position(), radius, offset -> offset.horizontalDistanceSqr() <= radius * radius)) {
                SkillDamage.hit(player, target, name, amount);
            }
        }
    }

    private static List<LivingEntity> targets(ServerPlayer owner, Vec3 center, double radius, Predicate<Vec3> footprint) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                target -> SkillTargets.validTarget(owner, target) && footprint.test(target.position().subtract(center)));
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        var growth = WeaponGrowth.read(stack);
        add(lines, "hyouka.name");
        add(lines, "hyouka.cooldown", WeaponText.seconds(timing.skillCooldown()));
        add(lines, "hyouka.description");
        add(lines, "hyouka.damage", percent(tuning.hyouka(), growth));
        add(lines, "soumetsu.name");
        add(lines, "soumetsu.cost", timing.burstCost(), WeaponText.seconds(timing.burstCooldown()));
        add(lines, "soumetsu.description");
        add(lines, "soumetsu.cuts", percent(tuning.cut(), growth));
        add(lines, "soumetsu.bloom", percent(tuning.bloom(), growth));
    }

    private static String percent(DamageScale scale, WeaponGrowth growth) {
        return WeaponText.number(100 * scale.ratio(growth));
    }

    private static void add(List<Component> lines, String key, Object... arguments) {
        lines.add(Component.translatable("skill.teyvat_equipment." + key, arguments)
                .withStyle(key.endsWith(".name") ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }
}
