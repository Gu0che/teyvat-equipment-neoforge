package com.guoche.teyvat_equipment.combat.effect;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

public final class SkillDamage extends DamageSource {
    private final LivingEntity target;
    private final Component weaponName;
    private boolean confirmed;

    private SkillDamage(ServerPlayer owner, LivingEntity target, Component weaponName) {
        super(owner.damageSources().playerAttack(owner).typeHolder(), owner, owner);
        this.target = target;
        this.weaponName = weaponName;
    }

    public static boolean hit(ServerPlayer owner, LivingEntity target, Component weaponName, float amount) {
        if (!Float.isFinite(amount) || amount <= 0) {
            return false;
        }
        SkillDamage source = new SkillDamage(owner, target, weaponName);
        return target.hurt(source, amount) && source.confirmed;
    }

    public void confirm(LivingEntity victim) {
        if (victim == target) {
            confirmed = true;
        }
    }

    @Override
    public boolean is(TagKey<DamageType> tag) {
        return DamageTypeTags.BYPASSES_COOLDOWN.equals(tag) || super.is(tag);
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity victim) {
        return Component.translatable("death.attack.player.item", victim.getDisplayName(),
                getEntity().getDisplayName(), weaponName);
    }
}
