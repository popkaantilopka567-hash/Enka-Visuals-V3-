package com.enka.visuals.world;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.render.Theme;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;

/** Цвета неба/тумана и растяжка экрана. */
public final class Atmosphere {
    private Atmosphere() { }

    /** Можно ли трогать туман: не под водой/лавой/снегом и без слепоты/тьмы (их туман не убираем). */
    public static boolean fogAllowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.gameRenderer == null) return false;
        if (mc.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.NONE) return false;
        return !mc.player.hasStatusEffect(StatusEffects.BLINDNESS) && !mc.player.hasStatusEffect(StatusEffects.DARKNESS);
    }

    /** Цвет неба Enka с сохранением яркости ванильного неба (ночь остаётся тёмной). */
    public static int sky(int vanillaRgb) {
        EnkaConfig c = EnkaConfig.get();
        float bright = Math.max(Theme.r(vanillaRgb), Math.max(Theme.g(vanillaRgb), Theme.b(vanillaRgb)));
        int target = switch (c.skyMode) {
            case CUSTOM -> c.customColor1;
            case SUNSET -> 0xFF4A2147;
            case NIGHT -> 0xFF06070E;
            default -> Theme.accent(0.1f);
        };
        if (c.skyMode == EnkaConfig.SkyMode.NIGHT || c.skyMode == EnkaConfig.SkyMode.SUNSET) return target & 0xFFFFFF;
        float k = Math.min(1f, 0.35f + bright * 0.9f);
        int scaled = Theme.lerp(0xFF000000, target | 0xFF000000, k);
        return Theme.lerp(vanillaRgb | 0xFF000000, scaled, 0.7f) & 0xFFFFFF;
    }

    /** Множитель растяжки по горизонтали (1 = без изменений). */
    public static float aspectFactor() {
        EnkaConfig c = EnkaConfig.get();
        if (c.aspect == EnkaConfig.AspectMode.OFF) return 1f;
        if (c.aspect == EnkaConfig.AspectMode.CUSTOM) return c.stretch;
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getFramebufferWidth(), h = mc.getWindow().getFramebufferHeight();
        if (w <= 0 || h <= 0) return 1f;
        float window = w / (float) h;
        float target = switch (c.aspect) {
            case R4_3 -> 4f / 3f;
            case R5_4 -> 5f / 4f;
            case R16_10 -> 16f / 10f;
            default -> window;
        };
        return window / target;
    }
}
