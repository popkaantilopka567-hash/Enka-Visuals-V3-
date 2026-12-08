package com.enka.visuals.render;

import com.enka.visuals.config.EnkaConfig;
import net.minecraft.util.Util;

/** Цвета темы: акцентный градиент 1-5, стекло, текст. Все цвета ARGB. */
public final class Theme {
    private Theme() { }

    /** Акцентные цвета Enka 1-5. */
    public static final int[] ENKA = {0xFFFCDC4D, 0xFFCB793A, 0xFF9A031E, 0xFF5F0F40, 0xFF321325};
    /** Пинг-понг 1→5→1, чтобы перелив был бесшовным. */
    private static final int[] CYCLE = {0, 1, 2, 3, 4, 3, 2, 1};

    public static final int GLASS = 0x1C1C20;
    public static final int GLASS_DARK = 0x121215;
    public static final int TEXT = 0xFFF5F5F7;
    public static final int TEXT_DIM = 0xFFA1A1A8;
    public static final int TEXT_MUTED = 0xFF6E6E76;

    public static float time() { return (Util.getMeasuringTimeMs() % 3_600_000L) / 1000f; }

    private static float phase() { return time() * 0.12f * EnkaConfig.get().gradientSpeed; }

    /**
     * Цвет акцента в точке pos (0..1 вдоль элемента) с учётом анимированного перелива.
     */
    public static int accent(float pos) {
        EnkaConfig c = EnkaConfig.get();
        float t = fract(pos * 0.5f + phase());
        return switch (c.accentMode) {
            case SOLID -> c.customColor1 | 0xFF000000;
            case GRADIENT -> {
                float k = t < 0.5f ? t * 2f : 2f - t * 2f;
                yield lerp(c.customColor1 | 0xFF000000, c.customColor2 | 0xFF000000, smooth(k));
            }
            default -> sampleEnka(t);
        };
    }

    /** Цвет акцента без привязки к позиции (для одноцветных элементов). */
    public static int accent() { return accent(0f); }

    /** Тот же акцент, но светлее — чтобы тёмные цвета 4 и 5 читались как текст. */
    public static int accentText(float pos) { return lerp(accent(pos), 0xFFFFFFFF, 0.22f); }

    public static int sampleEnka(float t) {
        float f = fract(t) * CYCLE.length;
        int i = (int) f;
        float k = f - i;
        int a = ENKA[CYCLE[i % CYCLE.length]];
        int b = ENKA[CYCLE[(i + 1) % CYCLE.length]];
        return lerp(a, b, smooth(k));
    }

    /** Стекло: тёмно-серый с прозрачностью из настроек. */
    public static int glass(float alphaMul) {
        float a = EnkaConfig.get().glassOpacity * alphaMul;
        return argb(a, GLASS);
    }

    // ---------- цветовая математика ----------
    public static int argb(float alpha, int rgb) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int alpha(int color, float mul) {
        int a = (color >>> 24) & 0xFF;
        a = Math.round(a * Math.max(0f, Math.min(1f, mul)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + ((((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
        int r = (int) (((c1 >> 16) & 0xFF) + ((((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t));
        int g = (int) (((c1 >> 8) & 0xFF) + ((((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t));
        int b = (int) ((c1 & 0xFF) + (((c2 & 0xFF) - (c1 & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static float r(int c) { return ((c >> 16) & 0xFF) / 255f; }
    public static float g(int c) { return ((c >> 8) & 0xFF) / 255f; }
    public static float b(int c) { return (c & 0xFF) / 255f; }

    /** HSV → ARGB (h, s, v в 0..1). */
    public static int hsv(float h, float s, float v) {
        int rgb = java.awt.Color.HSBtoRGB(h, s, v);
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public static float[] toHsv(int c) {
        return java.awt.Color.RGBtoHSB((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, null);
    }

    public static float fract(float v) { return v - (float) Math.floor(v); }
    public static float smooth(float t) { return t * t * (3f - 2f * t); }
}
