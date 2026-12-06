package com.guoche.teyvat_equipment.client.sound;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.TeaChair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class TeaChairFlightSound extends AbstractTickableSoundInstance {
    private final TeaChair chair;

    private TeaChairFlightSound(TeaChair chair) {
        super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.chair = chair;
        looping = true;
        volume = 0;
        pitch = 1.35F;
        followChair();
    }

    @SubscribeEvent
    public static void onChairJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof TeaChair chair) {
            Minecraft.getInstance().getSoundManager().queueTickingSound(new TeaChairFlightSound(chair));
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (chair.isRemoved() || chair.level() != Minecraft.getInstance().level) {
            stop();
            return;
        }
        volume = chair.isVehicle() && chair.isMovingOnClient() ? .65F : 0;
        followChair();
    }

    private void followChair() {
        x = chair.getX();
        y = chair.getY();
        z = chair.getZ();
    }
}
