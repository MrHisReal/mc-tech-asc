package dev.mctechasc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = ComputerUpload.ID, value = Dist.CLIENT)
final class InteriorAmbience {
    private static SoundInstance fan;

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        boolean audible = game.level != null && game.level.dimension() == Visits.INTERIOR
                && game.options.getSoundSourceVolume(SoundSource.AMBIENT) > 0
                && game.options.getSoundSourceVolume(SoundSource.MASTER) > 0;
        if (audible) {
            if (fan == null || !game.getSoundManager().isActive(fan)) {
                fan = new SimpleSoundInstance(ComputerUpload.INTERIOR_FAN.getId(), SoundSource.AMBIENT,
                        0.75F, 1.0F, SoundInstance.createUnseededRandom(), true, 0,
                        SoundInstance.Attenuation.NONE, 0, 0, 0, true);
                game.getSoundManager().play(fan);
            }
        } else if (fan != null) {
            game.getSoundManager().stop(fan);
            fan = null;
        }
    }
}
