package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import net.minecraft.world.item.Item;

public final class WeaponEquipMotion {
    private static final long IDLE = Long.MIN_VALUE;
    private Item item;
    private int slot;
    private long selectedAt = IDLE;
    private boolean holdingHandUp;

    public void tick(Item selected, int selectedSlot, WeaponAnimationFamily family, boolean interrupted, long now) {
        if (item == null) {
            // Establish a baseline when the client first sees a player.
            item = selected;
            slot = selectedSlot;
            return;
        }
        if (item != selected || slot != selectedSlot) {
            item = selected;
            slot = selectedSlot;
            cancel();
            if (family != WeaponAnimationFamily.NONE) {
                selectedAt = now;
                holdingHandUp = true;
            }
        }
        if (interrupted) {
            cancel();
        }
    }

    public float progress(Item selected, int selectedSlot, WeaponAnimationFamily family, long now, float partialTick) {
        if (selectedAt == IDLE || item != selected || slot != selectedSlot) {
            return -1;
        }
        int duration = switch (family) {
            case SWORD -> 16;
            case CLAYMORE -> ClaymorePose.DRAW_TICKS;
            default -> 10;
        };
        float age = (now - selectedAt) + partialTick;
        return age < duration ? Math.max(0, age) / duration : -1;
    }

    public boolean holdMainHandUp(Item selected, int selectedSlot, WeaponAnimationFamily family, long now,
                           float nativeHeight) {
        if (holdingHandUp && progress(selected, selectedSlot, family, now, 0) < 0 && nativeHeight >= 1) {
            holdingHandUp = false;
        }
        return holdingHandUp;
    }

    public void skip(Item selected, int selectedSlot) {
        item = selected;
        slot = selectedSlot;
        cancel();
    }

    private void cancel() {
        selectedAt = IDLE;
        holdingHandUp = false;
    }
}
