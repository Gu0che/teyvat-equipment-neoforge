package com.guoche.teyvat_equipment.client.hud;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class StarBackgroundRenderer {
    private static final List<ResourceLocation> BACKGROUNDS = List.of(
            TeyvatEquipment.id("textures/slot/star_background_1.png"),
            TeyvatEquipment.id("textures/slot/star_background_2.png"),
            TeyvatEquipment.id("textures/slot/star_background_3.png"),
            TeyvatEquipment.id("textures/slot/star_background_4.png"),
            TeyvatEquipment.id("textures/slot/star_background_5.png"));

    private StarBackgroundRenderer() {
    }

    @SubscribeEvent
    public static void render(ContainerScreenEvent.Render.Background event) {
        var screen = event.getContainerScreen();
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem()) continue;
            var definition = SkillWeapon.definition(slot.getItem());
            if (definition != null) {
                event.getGuiGraphics().blit(BACKGROUNDS.get(definition.stars() - 1),
                        screen.getGuiLeft() + slot.x, screen.getGuiTop() + slot.y,
                        0F, 0F, 16, 16, 16, 16);
            }
        }
    }
}
