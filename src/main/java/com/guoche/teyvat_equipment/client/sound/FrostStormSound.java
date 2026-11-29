package com.guoche.teyvat_equipment.client.sound;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.MistsplitterFrost;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class FrostStormSound {
    private static final Map<MistsplitterFrost, Voice> TRACKED = new IdentityHashMap<>();
    private static int tick;

    private FrostStormSound() {}

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof MistsplitterFrost storm && storm.isStorm()) {
            TRACKED.put(storm, new Voice());
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        tick++;
        var iterator = TRACKED.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var storm = entry.getKey();
            var voice = entry.getValue();
            if (storm.level() != client.level) {
                if (voice.loop != null) voice.loop.finish();
                iterator.remove();
            } else if (storm.isRemoved()) {
                if (voice.loop == null || voice.loop.isStopped() || !client.getSoundManager().isActive(voice.loop)) {
                    iterator.remove();
                }
            } else if (tick >= voice.retryAt
                    && (voice.loop == null || !client.getSoundManager().isActive(voice.loop))) {
                if (voice.loop != null) voice.loop.finish();
                voice.loop = new Loop(storm);
                voice.retryAt = tick + 10;
                client.getSoundManager().play(voice.loop);
            }
        }
    }

    private static final class Voice {
        Loop loop;
        int retryAt;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final MistsplitterFrost storm;
        private float fade;

        Loop(MistsplitterFrost storm) {
            super(EquipmentRegistries.FROST_WIND_LOOP.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.storm = storm;
            looping = true;
            delay = 0;
            volume = 0;
            pitch = 1;
            relative = false;
            attenuation = Attenuation.LINEAR;
            followStorm();
        }

        @Override public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            boolean live = !storm.isRemoved() && storm.level() == Minecraft.getInstance().level;
            fade = live ? Math.min(1, fade + .1F) : Math.max(0, fade - .2F);
            volume = .85F * fade;
            followStorm();
            if (!live && fade == 0) stop();
        }

        private void followStorm() {
            x = storm.getX();
            y = storm.getY();
            z = storm.getZ();
        }

        void finish() { stop(); }
    }
}
