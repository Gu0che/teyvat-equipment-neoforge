package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.FreedomWind;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class FreedomAbility implements WeaponAbility {
    private final FreedomTuning tuning;
    private final int cooldown;
    private final int burstCost;
    private final int burstCooldown;
    private final AbilitySessions<Flight> flights = new AbilitySessions<>(Flight::new);

    public FreedomAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(FreedomTuning.CODEC.fieldOf("freedom").codec());
        var timing = entry.definition().timing();
        cooldown = timing.skillCooldown();
        burstCost = timing.burstCost();
        burstCooldown = timing.burstCooldown();
    }

    @Override public int holdTicks() { return tuning.chargeTicks(); }
    @Override public int heldSkillCooldown() { return cooldown; }
    @Override public boolean predictsUseSwing(boolean sneaking, boolean grounded) { return false; }
    @Override public boolean canBeginHeldUse(Player player) { return !player.isFallFlying(); }
    @Override public boolean predictsAirborneHeldAction() { return true; }

    @Override
    public boolean onHeldUseTick(Player player, ItemStack stack, int elapsed) {
        if (elapsed >= holdTicks()) return false;
        if (player.level().isClientSide) {
            if (StackDisplay.read(stack).skillReadyAt() <= player.level().getGameTime()) {
                double progress = (double) elapsed / holdTicks();
                double radius = tuning.tap().radius() + (tuning.charged().radius() - tuning.tap().radius()) * progress;
                FreedomVisuals.gather(player.level(), player.position(), elapsed, radius);
            }
            return false;
        }
        // The native use tick decrements the remaining time after invoking the item.
        return elapsed + 1 == holdTicks();
    }

    @Override
    public boolean canStart(ServerPlayer owner, boolean burst) {
        return burst || (!owner.isPassenger() && !owner.isFallFlying() && flights.get(owner) == null);
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        if (!burst) {
            launch(owner, stack, tuning.tap());
            return;
        }
        var autumn = tuning.autumn();
        var growth = WeaponGrowth.read(stack);
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        long now = PlayerCombatState.now(owner);
        var level = owner.serverLevel();
        level.playSound(null, owner.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, .45F, .7F);
        FreedomVisuals.windup(level, owner.position(), 0, autumn.windup());
        CombatRuntime.schedule(level, new FreedomAftermath.AutumnStart(owner.getUUID(), now, now + autumn.windup(),
                stack.getHoverName().copy(), autumn, tuning.height(), autumn.initial().damage(attack, growth),
                autumn.pulse().damage(attack, growth)));
    }

    @Override
    public void castHeld(ServerPlayer owner, ItemStack stack) {
        launch(owner, stack, tuning.charged());
    }

    private void launch(ServerPlayer owner, ItemStack stack, FreedomTuning.Launch launch) {
        // Keep the completed charge in native use until the player releases the key.
        var level = owner.serverLevel();
        var origin = owner.position();
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var growth = WeaponGrowth.read(stack);
        var flight = flights.getOrCreate(owner);
        flight.weapon = stack;
        flight.name = stack.getHoverName().copy();
        flight.until = PlayerCombatState.now(owner) + tuning.plungeWindow();
        flight.launch = launch;
        flight.plungeDamage = tuning.plungeDamage().damage(attack, growth);
        flight.trail = FreedomWind.spawn(owner, origin, FreedomWind.Effect.TRAIL, launch.radius(), tuning.plungeWindow() + 1);

        float amount = (float) (tuning.updraftDamage().damage(attack, growth) * launch.damageMultiplier());
        for (var target : FreedomForces.targets(owner, origin, launch.radius(), tuning.height())) {
            if (SkillDamage.hit(owner, target, flight.name, amount) && tuning.particlesPerHit() > 0) {
                ElementalParticle.spawn(owner, target.position().add(0, target.getBbHeight() * .5, 0), tuning.particlesPerHit());
            }
            FreedomForces.gather(target, origin, tuning.gatherImpulse(), tuning.targetLift());
        }

        var motion = owner.getDeltaMovement();
        owner.fallDistance = 0;
        owner.setOnGround(false);
        slowFalling(owner);
        applyMotion(owner, new Vec3(motion.x, launch.velocity(), motion.z));
        FreedomVisuals.burst(level, origin.add(0, .3, 0), launch.radius());
        level.playSound(null, owner.blockPosition(), EquipmentRegistries.WIND_BURST.get(), SoundSource.PLAYERS, .85F, 1.05F);
    }

    @Override
    public SecondaryInput heldUseInput(ServerPlayer owner, ItemStack stack) {
        var flight = flights.get(owner);
        if (flight == null) return SecondaryInput.PASS;
        if (!valid(owner, flight) || owner.isUsingItem() || flight.plunged || flight.disarmed
                || flight.weapon != stack || owner.onGround()) {
            return SecondaryInput.REJECTED;
        }
        flight.plunged = true;
        dive(owner);
        owner.serverLevel().playSound(null, owner.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, .6F, .8F);
        return SecondaryInput.ACCEPTED;
    }

    @Override
    public boolean protectFall(ServerPlayer owner) {
        var flight = flights.get(owner);
        if (flight == null || !valid(owner, flight)) return false;
        boolean protectedLanding = land(owner, flight);
        flights.ownerLeft(owner.getUUID());
        return protectedLanding;
    }

    @Override
    public void tick(ServerLevel level) {
        flights.tick(level, (owner, flight) -> {
            if (!valid(owner, flight)) return true;
            if (owner.getMainHandItem() != flight.weapon) flight.disarmed = true;
            if (flight.plunged && owner.isFallFlying()) dive(owner);
            return owner.onGround() && land(owner, flight);
        });
    }

    private static boolean valid(ServerPlayer owner, Flight flight) {
        return owner.isAlive() && !owner.isSpectator() && !owner.isPassenger() && !flight.landed
                && PlayerCombatState.now(owner) <= flight.until;
    }

    private boolean land(ServerPlayer owner, Flight flight) {
        if (flight.landed) return false;
        // The native fall event and ground tick can meet in the same tick.
        flight.landed = true;
        if (!flight.plunged || flight.disarmed || owner.getMainHandItem() != flight.weapon) return true;
        var land = owner.position();
        for (var target : FreedomForces.targets(owner, land, tuning.plungeRadius(), tuning.height())) {
            SkillDamage.hit(owner, target, flight.name, flight.plungeDamage);
        }
        FreedomAftermath.openHole(owner, land, flight.launch, tuning.height(), tuning.holePull());
        var level = owner.serverLevel();
        level.playSound(null, owner.blockPosition(), EquipmentRegistries.WIND_SMASH.get(), SoundSource.PLAYERS, .95F, 1);
        level.playSound(null, owner.blockPosition(), EquipmentRegistries.WIND_BURST.get(), SoundSource.PLAYERS, .7F, .85F);
        owner.resetAttackStrengthTicker();
        return true;
    }

    private void slowFalling(ServerPlayer owner) {
        var current = owner.getEffect(MobEffects.SLOW_FALLING);
        if (current != null && (current.isInfiniteDuration() || current.getDuration() >= tuning.slowFallingTicks())) return;
        owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, tuning.slowFallingTicks(),
                current == null ? 0 : current.getAmplifier(), current != null && current.isAmbient(),
                current != null && current.isVisible(), current != null && current.showIcon()), owner);
    }

    private void dive(ServerPlayer owner) {
        if (owner.isFallFlying()) {
            owner.stopFallFlying();
            FreedomWind.syncStoppedGliding(owner);
        }
        var motion = owner.getDeltaMovement();
        applyMotion(owner, new Vec3(motion.x * .25, -tuning.plungeSpeed(), motion.z * .25));
    }

    private static void applyMotion(ServerPlayer owner, Vec3 motion) {
        owner.setDeltaMovement(motion);
        owner.hurtMarked = true;
        if (owner.connection != null && owner.connection.isAcceptingMessages()) {
            owner.connection.send(new ClientboundSetEntityMotionPacket(owner));
        }
    }

    @Override public void ownerLeft(UUID id) { flights.ownerLeft(id); }
    @Override public void unload(ServerLevel level) { flights.unload(level); }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        FreedomTooltip.append(stack, lines, tuning, cooldown, burstCost, burstCooldown);
    }

    private static final class Flight implements AbilitySessions.Session {
        ItemStack weapon;
        Component name;
        long until;
        FreedomTuning.Launch launch;
        float plungeDamage;
        FreedomWind trail;
        boolean plunged;
        boolean disarmed;
        boolean landed;

        @Override public void discard() {
            if (trail != null) trail.discard();
        }
    }
}
