package com.enka.visuals.hud;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Кастомный прицел. Рисуется вместо ванильного только в виде от первого лица. */
public final class Crosshair {
    private Crosshair() { }

    public static boolean shouldReplace() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return EnkaConfig.get().crosshair && mc.player != null;
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return;
        if (mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.player.isSpectator()) return;
        EnkaConfig c = EnkaConfig.get();

        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        float cd = mc.player.getAttackCooldownProgress(0f);
        float gapF = c.chGap + (c.chDynamic ? (1f - cd) * 4f : 0f);
        int gap = Math.round(gapF), size = Math.round(c.chSize), t = Math.max(1, Math.round(c.chThickness));
        int col = switch (c.chColor) {
            case ACCENT -> Theme.accentText(0f);
            case CUSTOM -> c.customColor1 | 0xFF000000;
            default -> 0xFFFFFFFF;
        };
        int outline = 0xC0000000;
        int lo = t / 2, hi = t - lo;

        switch (c.crosshairStyle) {
            case DOT -> dot(ctx, cx, cy, Math.max(1, t), col, c.chOutline);
            case CIRCLE -> {
                int r = Math.max(2, size);
                if (c.chOutline) RenderUtil.ring(ctx, cx, cy, r + 1, 0x90000000);
                RenderUtil.ring(ctx, cx, cy, r, col);
                dot(ctx, cx, cy, 1, col, c.chOutline);
            }
            default -> {
                boolean top = c.crosshairStyle != EnkaConfig.CrosshairStyle.T_SHAPE;
                // левая, правая, нижняя, верхняя линии
                bar(ctx, cx - gap - size, cy - lo, cx - gap, cy + hi, col, c.chOutline, outline);
                bar(ctx, cx + gap + 1, cy - lo, cx + gap + 1 + size, cy + hi, col, c.chOutline, outline);
                bar(ctx, cx - lo, cy + gap + 1, cx + hi, cy + gap + 1 + size, col, c.chOutline, outline);
                if (top) bar(ctx, cx - lo, cy - gap - size, cx + hi, cy - gap, col, c.chOutline, outline);
                if (c.crosshairStyle == EnkaConfig.CrosshairStyle.CROSS_DOT) dot(ctx, cx, cy, 1, col, c.chOutline);
            }
        }
    }

    private static void bar(DrawContext ctx, int x1, int y1, int x2, int y2, int col, boolean outline, int oc) {
        if (outline) ctx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, oc);
        ctx.fill(x1, y1, x2, y2, col);
    }

    private static void dot(DrawContext ctx, int cx, int cy, int r, int col, boolean outline) {
        if (outline) ctx.fill(cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1, 0xC0000000);
        ctx.fill(cx - r, cy - r, cx + r, cy + r, col);
    }
}
