package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public final class AmosAbility implements WeaponAbility {
    private final AmosTuning tuning;
    private final AmosFrost frost;
    private final AbilitySessions<Session> sessions;

    public AmosAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(AmosTuning.CODEC);
        frost = new AmosFrost(tuning);
        sessions = new AbilitySessions<>(() -> new Session(new AmosLotus(tuning), new AmosRain(tuning)));
    }

    public int chargeTicks() {
        return tuning.chargeTicks();
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        var origin = owner.position();
        long now = PlayerCombatState.now(owner);
        var growth = WeaponGrowth.read(stack);
        var name = stack.getHoverName().copy();
        double attack = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (owner.isUsingItem() && owner.getUseItem() == stack) owner.stopUsingItem();
        var state = sessions.getOrCreate(owner);
        if (burst) {
            state.rain.cast(owner, origin, name, AmosTuning.damage(tuning.icicleDamage(), attack, growth), now);
        } else {
            state.lotus.cast(owner, stack, origin, name, AmosTuning.damage(tuning.lotusDamage(), attack, growth), now);
        }
    }

    public void chargeCue(ServerPlayer owner, int ticks) {
        frost.chargeCue(owner, ticks);
    }

    public void trackShot(ServerPlayer owner, AbstractArrow arrow, ItemStack weapon, int ticks) {
        frost.trackShot(owner, arrow, weapon, ticks);
    }

    public boolean impact(AbstractArrow arrow, HitResult impact) {
        return frost.impact(arrow, impact);
    }

    @Override
    public void onDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source) {
        frost.onDamage(attacker, victim, source);
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        AmosTooltip.append(stack, lines, tuning);
    }

    @Override
    public void tick(ServerLevel level) {
        frost.tick(level);
        sessions.tick(level, (player, state) -> {
            long now = PlayerCombatState.now(player);
            state.lotus.tick(player, now);
            state.rain.tick(player, now);
            return state.lotus.idle() && state.rain.idle();
        });
    }

    static boolean valid(ServerPlayer player, Level level) {
        return player.level() == level && player.isAlive() && !player.isRemoved() && !player.isSpectator();
    }

    @Override
    public void ownerLeft(UUID owner) {
        sessions.ownerLeft(owner);
        frost.ownerLeft(owner);
    }

    @Override
    public void unload(ServerLevel level) {
        sessions.unload(level);
        frost.unload(level);
    }

    private record Session(AmosLotus lotus, AmosRain rain) implements AbilitySessions.Session {
        @Override
        public void discard() {
            lotus.discard();
            rain.discard();
        }
    }
}
