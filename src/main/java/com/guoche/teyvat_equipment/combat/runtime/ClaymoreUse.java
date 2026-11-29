package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import net.minecraft.world.entity.player.Player;

public final class ClaymoreUse {
    private ClaymoreUse() {}

    public static boolean holds(Player player) {
        var definition = SkillWeapon.definition(player.getMainHandItem());
        return player.isAlive() && !player.isSpectator() && definition != null
                && definition.animationFamily() == WeaponAnimationFamily.CLAYMORE;
    }
}
