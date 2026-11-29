package com.guoche.teyvat_equipment.combat.effect;

import com.guoche.teyvat_equipment.combat.runtime.BetterCombatWeapons;
import com.guoche.teyvat_equipment.combat.runtime.MeleeCharge;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;

public final class ChargedMeleeDamage extends DamageSource {
    private ChargedMeleeDamage(DamageSource source) {
        super(source.typeHolder(), source.getDirectEntity(), source.getEntity());
    }

    public static DamageSource forAttack(DamageSource source, Player player) {
        if (!(player instanceof ServerPlayer) || player.isAutoSpinAttack() || !MeleeCharge.fullyRecharged(player)) {
            return source;
        }
        var stack = player.getMainHandItem();
        var definition = SkillWeapon.definition(stack);
        if (definition == null) return source;
        var family = definition.animationFamily();
        if (!family.melee()
                || BetterCombatWeapons.hasAttacks(stack)) {
            return source;
        }
        return new ChargedMeleeDamage(source);
    }

    @Override
    public boolean is(TagKey<DamageType> tag) {
        return DamageTypeTags.BYPASSES_COOLDOWN.equals(tag) || super.is(tag);
    }
}
