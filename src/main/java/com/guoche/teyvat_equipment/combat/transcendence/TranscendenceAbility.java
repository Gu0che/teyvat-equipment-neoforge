package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.combat.runtime.AbilitySessions;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponAbility;
import com.guoche.teyvat_equipment.entity.TeaChair;
import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class TranscendenceAbility implements WeaponAbility {
    public enum Input { PRESS, HOLD, RELEASE, CANCEL }
    private final TranscendenceTuning tuning;
    private final AbilitySessions<TranscendenceAttack> attacks;

    public TranscendenceAbility(WeaponDefinitions.Entry entry) {
        tuning = entry.decode(TranscendenceTuning.CODEC);
        if (tuning.heat().unlockHeat() >= tuning.heat().heatMax()) {
            throw new IllegalArgumentException(entry.id() + ": unlock_heat must be below heat_max");
        }
        attacks = new AbilitySessions<>(() -> new TranscendenceAttack(tuning));
    }

    @Override
    public boolean usesCustomMelee() {
        return true;
    }

    public static void input(ServerPlayer player, Input command, int slot, int sequence) {
        if (!TranscendenceAttack.valid(player, slot)) return;
        ItemStack weapon = player.getMainHandItem();
        if (CombatRuntime.ability(weapon) instanceof TranscendenceAbility ability) {
            var attack = command == Input.PRESS ? ability.attacks.getOrCreate(player) : ability.attacks.get(player);
            if (attack != null) attack.input(player, weapon, command, slot, sequence);
        }
    }

    @Override
    public boolean canStart(ServerPlayer owner, boolean burst) {
        return !owner.isPassenger() || owner.getVehicle() instanceof TeaChair;
    }

    @Override
    public boolean singleUsePress() {
        return true;
    }

    @Override
    public boolean predictsUseSwing(boolean sneaking, boolean grounded) {
        return false;
    }

    @Override
    public void cast(ServerPlayer owner, ItemStack stack, boolean burst) {
        var attack = attacks.getOrCreate(owner);
        var state = TranscendenceState.read(stack).expire(owner.serverLevel().getGameTime());
        if (burst) {
            attack.discard();
            TeaChair.detach(owner);
            TranscendenceSkills.burst(owner, stack, state, tuning);
            state.spend().write(stack);
        } else {
            attack.clearHeat(stack);
            TeaChair.detach(owner);
            state.cool(state.heat(), owner.serverLevel().getGameTime(), tuning).write(stack);
            TranscendenceSkills.skill(owner, stack, state.heat() > tuning.skills().empoweredHeat(), tuning);
        }
    }

    @Override
    public void inventoryTick(ServerPlayer owner, ItemStack stack) {
        var state = TranscendenceState.read(stack);
        long now = owner.serverLevel().getGameTime();
        var current = state.expire(now);
        var attack = attacks.get(owner);
        if (attack == null || !attack.firing(stack)) {
            if (current.heat() > 0 && current.heatAt() < now) {
                var heat = tuning.heat();
                long elapsed = Math.max(1, now - current.heatAt());
                // Time out of the inventory cools at the stored rate without awarding tactics.
                double missed = Math.min(current.heat(), (elapsed - 1) * heat.storedCooling() / 20);
                if (missed > 0) {
                    double remaining = current.heat() - missed;
                    current = current.heat(remaining, current.overloaded() && remaining >= heat.unlockHeat(), now - 1);
                }
                double cooling = owner.getMainHandItem() == stack ? heat.heldCooling() : heat.storedCooling();
                current = current.cool(cooling / 20, now, tuning);
            }
        }
        current.write(stack);
    }

    @Override
    public void tick(ServerLevel level) {
        attacks.tick(level, (player, attack) -> attack.tick(player));
    }

    @Override
    public void ownerLeft(UUID owner) {
        attacks.ownerLeft(owner);
    }

    @Override
    public void unload(ServerLevel level) {
        attacks.unload(level);
    }

    @Override
    public void appendDetails(ItemStack stack, List<Component> lines) {
        var growth = WeaponGrowth.read(stack);
        var solve = tuning.solve();
        var damage = tuning.damage();
        LegacySkillText.append(stack, lines, Map.ofEntries(
                Map.entry("normal", WeaponText.percent(damage.normal().ratio(growth))),
                Map.entry("charged", WeaponText.percent(damage.charged().ratio(growth))),
                Map.entry("ray", WeaponText.percent(damage.ray().ratio(growth))),
                Map.entry("chargedHoldTime", WeaponText.seconds(solve.holdTicks())),
                Map.entry("chargedInterval", WeaponText.seconds(solve.shotIntervalTicks())),
                Map.entry("chargedRayInterval", WeaponText.seconds(solve.rayIntervalTicks())),
                Map.entry("chargedDuration", WeaponText.seconds(solve.firingTicks())),
                Map.entry("heatMax", WeaponText.number(tuning.heat().heatMax())),
                Map.entry("heatLockThreshold", WeaponText.number(tuning.heat().unlockHeat())),
                Map.entry("duration", WeaponText.seconds(tuning.chair().chairTicks())),
                Map.entry("e0", WeaponText.percent(damage.e0().ratio(growth))),
                Map.entry("bomb", WeaponText.percent(damage.bomb().ratio(growth))),
                Map.entry("beam", WeaponText.percent(damage.beam().ratio(growth)))));
    }

    public double heatFraction(ItemStack stack) {
        return TranscendenceState.read(stack).heat() / tuning.heat().heatMax();
    }
}
