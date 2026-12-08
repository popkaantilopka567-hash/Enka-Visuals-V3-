package com.enka.visuals;

import com.enka.visuals.config.EnkaConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Звуки мода. Они не регистрируются в реестре (чтобы не было рассинхрона с сервером),
 * а проигрываются по id из assets/enka/sounds.json.
 * Свои звуки: замени файлы в assets/enka/sounds/ui/hover.ogg и click.ogg.
 */
public final class Sounds {
    private Sounds() { }

    public static final SoundEvent HOVER = of("ui.hover");
    public static final SoundEvent CLICK = of("ui.click");

    public static SoundEvent of(String id) { return SoundEvent.of(Identifier.of("enka", id)); }

    public static void play(SoundEvent e, float volume, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSoundManager() == null || volume <= 0.001f) return;
        mc.getSoundManager().play(PositionedSoundInstance.ui(e, pitch, volume));
    }

    public static void hover() {
        EnkaConfig c = EnkaConfig.get();
        if (c.menuSounds) play(HOVER, c.menuVolume * 0.7f, 1.0f);
    }

    public static void click() {
        EnkaConfig c = EnkaConfig.get();
        if (c.menuSounds) play(CLICK, c.menuVolume, 1.0f);
    }
}
