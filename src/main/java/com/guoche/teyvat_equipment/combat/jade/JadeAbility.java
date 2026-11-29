package com.guoche.teyvat_equipment.combat.jade;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.ScheduledEffect;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.network.SkillPoseNetwork;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class JadeAbility implements WeaponAbility {
    static final int HEALTH_DRAIN_PERCENT = 2;
    static final int HEALTH_DRAIN_INTERVAL = 20;
    private final AbilitySessions<Session> sessions = new AbilitySessions<>(Session::new);
    private final Map<ServerLevel, JadeVisuals.Impacts> impacts = new IdentityHashMap<>();
    private final ResourceLocation id;
    private final JadeTuning tuning;

    public JadeAbility(WeaponDefinitions.Entry entry) {
        id = entry.definition().ability();
        tuning = entry.decode(JadeTuning.CODEC);
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        JadeTooltip.append(stack, lines, tuning);
    }

    @Override
    public int skillCharges() {
        return tuning.charges();
    }

    @Override
    public boolean predictsUseSwing(boolean sneaking, boolean grounded) {
        // E and a possible airborne plunge receive one server-confirmed pose instead.
        return sneaking && grounded;
    }

    @Override
    public boolean canStart(ServerPlayer owner, boolean burst) {
        Session state = sessions.get(owner);
        return !owner.isPassenger() && !owner.isUsingItem() && (state == null || !state.plunging);
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        long now = PlayerCombatState.now(owner);
        Session session = sessions.getOrCreate(owner);
        var growth = WeaponGrowth.read(stack);
        var name = stack.getHoverName().copy();
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (burst) {
            CombatRuntime.schedule(owner.serverLevel(), new BurstStart(id, owner.getUUID(), now + tuning.windup(),
                    stack, session, new BurstDamage(name, tuning.normal().damage(attack, growth),
                    tuning.plunge().damage(attack, growth))));
            JadeVisuals.beginBurst(owner);
        } else {
            session.dashStack = stack;
            session.dash = new JadeDash(owner, tuning, name, tuning.dash().damage(attack, growth), now, !session.active(owner, now));
            if (session.dash.start(owner)) {
                SkillPoseNetwork.jadeDash(owner);
            } else {
                session.dash = null;
                SkillPoseNetwork.meleeAttack(owner);
            }
        }
    }

    @Override
    public SecondaryInput secondaryInput(ServerPlayer owner, ItemStack stack) {
        Session session = sessions.get(owner);
        long now = PlayerCombatState.now(owner);
        if (session == null || !session.active(owner, now) || owner.onGround()) {
            return SecondaryInput.PASS;
        }
        if (!airborne(owner) || session.plunging || now < session.plungeReady
                || owner.getY() - session.groundY < 1.5) {
            return SecondaryInput.REJECTED;
        }
        session.dash = null;
        session.plunging = true;
        session.fallProtected = true;
        JadeDash.applyMotion(owner, new Vec3(0, -2, 0));
        SkillPoseNetwork.meleeAttack(owner);
        return SecondaryInput.ACCEPTED;
    }

    @Override
    public void onChargedMelee(ServerPlayer owner, LivingEntity target) {
        Session session = sessions.get(owner);
        long now = PlayerCombatState.now(owner);
        if (session != null && session.active(owner, now) && now >= session.normalReady
                && SkillTargets.canHit(owner, target)
                && SkillDamage.hit(owner, target, session.damage.weapon(), session.damage.normal())) {
            session.normalReady = now + 12;
        }
    }

    @Override
    public boolean protectFall(ServerPlayer player) {
        Session session = sessions.get(player);
        return session != null && (session.fallProtected || session.active(player, PlayerCombatState.now(player)));
    }

    @Override
    public void tick(ServerLevel level) {
        var visuals = impacts.get(level);
        if (visuals != null) {
            visuals.tick(level);
            if (visuals.idle(level)) {
                impacts.remove(level);
            }
        }
        sessions.tick(level, this::tick);
    }

    private boolean tick(ServerPlayer player, Session session) {
        long now = PlayerCombatState.now(player);
        boolean active = session.active(player, now);
        if (player.onGround()) {
            session.groundY = player.getY();
            session.jumped = false;
            if (session.plunging && active) {
                for (var target : SkillTargets.around(player, tuning.plungeRadius(), tuning.plungeRadius())) {
                    SkillDamage.hit(player, target, session.damage.weapon(), session.damage.plunge());
                }
                session.plungeReady = now + 20;
                impacts.computeIfAbsent(player.serverLevel(), ignored -> new JadeVisuals.Impacts())
                        .land(player.serverLevel(), player.position(), tuning.plungeRadius());
            }
            session.plunging = false;
            session.fallProtected = false;
        } else if (airborne(player)) {
            if (active) {
                session.fallProtected = true;
                Vec3 velocity = player.getDeltaMovement();
                if (session.plunging) {
                    JadeDash.applyMotion(player, new Vec3(0, -2, 0));
                } else if (!session.jumped && velocity.y > 0) {
                    double height = Math.max(0, tuning.jumpHeight() - Math.max(0, player.getY() - session.groundY));
                    JadeDash.applyMotion(player, new Vec3(velocity.x, jumpVelocity(height), velocity.z));
                    session.jumped = true;
                }
            }
        } else {
            session.plunging = false;
            session.fallProtected = false;
        }
        if (session.fallProtected) {
            player.fallDistance = 0;
        }
        if (active) {
            long remaining = session.endsAt - now;
            long age = tuning.duration() - remaining;
            if (remaining % 4 == 0) {
                JadeVisuals.aura(player.serverLevel(), player.position(), now);
            }
            if (age < 12 && age % 4 == 0) {
                JadeVisuals.mask(player);
            }
            int lease = (int) Math.min(2, remaining);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, lease, 1, true, false, true));
            if (now >= session.drainAt) {
                if (player.getHealth() > 1) {
                    player.setHealth(Math.max(1, player.getHealth() * (1 - HEALTH_DRAIN_PERCENT / 100F)));
                }
                session.drainAt = now + HEALTH_DRAIN_INTERVAL;
            }
        } else {
            session.burstStack = ItemStack.EMPTY;
            session.plunging = false;
        }
        if (session.dash != null) {
            if (session.dashStack != player.getMainHandItem()) {
                session.dash.stop(player);
                session.dash = null;
            } else if (!session.dash.tick(player, now)) {
                session.dash = null;
            }
        }
        return session.dash == null && !active && !session.fallProtected && now >= session.pendingUntil;
    }

    private static boolean airborne(ServerPlayer player) {
        return !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isFallFlying()
                && !player.isPassenger() && !player.getAbilities().flying;
    }

    private static double jumpVelocity(double height) {
        double low = 0;
        double high = 4;
        for (int step = 0; step < 24; step++) {
            double velocity = (low + high) / 2;
            double apex = 0;
            for (double speed = velocity; speed > 0; speed = (speed - 0.08) * 0.98) {
                apex += speed;
            }
            if (apex < height) {
                low = velocity;
            } else {
                high = velocity;
            }
        }
        return (low + high) / 2;
    }

    @Override
    public void unload(ServerLevel level) {
        impacts.remove(level);
        sessions.unload(level);
    }

    @Override
    public void ownerLeft(UUID owner) {
        sessions.ownerLeft(owner);
    }

    private static final class Session implements AbilitySessions.Session {
        ItemStack dashStack = ItemStack.EMPTY;
        ItemStack burstStack = ItemStack.EMPTY;
        JadeDash dash;
        long pendingUntil;
        BurstDamage damage;
        long endsAt;
        long drainAt;
        long normalReady;
        long plungeReady;
        double groundY;
        boolean plunging;
        boolean jumped;
        boolean fallProtected;

        boolean active(ServerPlayer player, long now) {
            return now < endsAt && burstStack == player.getMainHandItem();
        }
    }

    private record BurstDamage(Component weapon, float normal, float plunge) {
    }

    private final class BurstStart implements ScheduledEffect {
        private final ResourceLocation ability;
        private final UUID owner;
        private final long dueAt;
        private final ItemStack stack;
        private final Session session;
        private final BurstDamage damage;

        BurstStart(ResourceLocation ability, UUID owner, long dueAt, ItemStack stack, Session session, BurstDamage damage) {
            this.ability = ability;
            this.owner = owner;
            this.dueAt = dueAt;
            this.stack = stack;
            this.session = session;
            this.damage = damage;
            session.pendingUntil = dueAt;
        }

        @Override
        public ResourceLocation ability() {
            return ability;
        }

        @Override
        public UUID owner() {
            return owner;
        }

        @Override
        public long dueAt() {
            return dueAt;
        }

        @Override
        public void windup(ServerPlayer player, long now) {
            if (player.getMainHandItem() != stack) {
                CombatRuntime.cancel(player.serverLevel(), this);
                session.pendingUntil = now;
                return;
            }
            int age = tuning.windup() - (int) (dueAt - now);
            if (age > 0 && age % 2 == 0) {
                JadeVisuals.windup(player, age, age / (double) tuning.windup());
            }
        }

        @Override
        public void resolve(ServerPlayer player) {
            if (player.getMainHandItem() != stack) {
                return;
            }
            JadeVisuals.resolveBurst(player);
            session.burstStack = stack;
            session.damage = damage;
            session.endsAt = dueAt + tuning.duration();
            session.drainAt = dueAt + HEALTH_DRAIN_INTERVAL;
            session.groundY = player.getY();
            session.jumped = false;
        }
    }
}
