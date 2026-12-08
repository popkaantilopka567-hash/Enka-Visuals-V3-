package com.enka.visuals.render;

import net.minecraft.util.Util;

/** Плавные анимации, не зависящие от FPS. */
public final class Anim {
    private Anim() { }

    private static long last = Util.getMeasuringTimeNano();
    private static float dt = 0.016f;

    /** Вызывать один раз в кадр (в начале отрисовки экрана). */
    public static void frame() {
        long now = Util.getMeasuringTimeNano();
        // HUD и экран могут вызвать frame() в одном кадре — второй вызов игнорируем
        if (now - last < 1_000_000L) return;
        dt =Math.min(0.1f, Math.max(0.0005f, (now - last) / 1_000_000_000f));
        last = now;
    }

    public static float dt() { return dt; }

    /** Экспоненциальное приближение к цели; speed ≈ «во сколько раз в секунду». */
    public static float to(float current, float target, float speed) {
        float k = 1f - (float) Math.exp(-speed * dt);
        float v = current + (target - current) * k;
        return Math.abs(target - v) < 0.0005f ? target : v;
    }

    public static float easeOutBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
    }

    public static float easeOutCubic(float t) { return 1f - (float) Math.pow(1f - t, 3); }
}
