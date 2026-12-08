package com.enka.visuals.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * Рисование интерфейса: сглаженные скруглённые прямоугольники, мягкие тени,
 * стекло в стиле liquid glass / Aero, градиенты и градиентный текст.
 * Скругления берутся из текстуры высокого разрешения с линейной фильтрацией,
 * поэтому углы не пикселятся на любом масштабе интерфейса.
 */
public final class RenderUtil {
    private RenderUtil() { }

    public static final Identifier CIRCLE = Identifier.of("enka", "textures/gui/circle.png");
    public static final Identifier SHADOW = Identifier.of("enka", "textures/gui/shadow.png");
    public static final Identifier GLOW = Identifier.of("enka", "textures/gui/glow.png");
    public static final Identifier RING = Identifier.of("enka", "textures/gui/ring.png");

    private static final int CIRCLE_TEX = 128;
    private static final int CIRCLE_HALF = 64;

    // ------------------------------------------------------------------ базовые фигуры

    /** Скруглённый прямоугольник одного цвета. */
    public static void roundRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { ctx.fill(x, y, x + w, y + h, color); return; }
        corner(ctx, x, y, r, 0, 0, color);
        corner(ctx, x + w - r, y, r, CIRCLE_HALF, 0, color);
        corner(ctx, x, y + h - r, r, 0, CIRCLE_HALF, color);
        corner(ctx, x + w - r, y + h - r, r, CIRCLE_HALF, CIRCLE_HALF, color);
        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + r, y + h - r, color);
        ctx.fill(x + w - r, y + r, x + w, y + h - r, color);
    }

    private static void corner(DrawContext ctx, int x, int y, int r, int u, int v, int color) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, x, y, u, v, r, r,
                CIRCLE_HALF, CIRCLE_HALF, CIRCLE_TEX, CIRCLE_TEX, color);
    }

    /** Круг (точка, ручка переключателя и т.п.). */
    public static void circle(DrawContext ctx, int cx, int cy, int radius, int color) {
        int d = radius * 2;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, cx - radius, cy - radius, 0, 0, d, d,
                CIRCLE_TEX, CIRCLE_TEX, CIRCLE_TEX, CIRCLE_TEX, color);
    }

    /** Тонкое кольцо (кружок прицела). */
    public static void ring(DrawContext ctx, int cx, int cy, int radius, int color) {
        int d = radius * 2;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, RING, cx - radius, cy - radius, 0, 0, d, d,
                64, 64, 64, 64, color);
    }

    /** Мягкое радиальное свечение. */
    public static void glow(DrawContext ctx, int cx, int cy, int radius, int color) {
        int d = radius * 2;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, GLOW, cx - radius, cy - radius, 0, 0, d, d,
                128, 128, 128, 128, color);
    }

    /** Мягкая тень вокруг прямоугольника (9-slice). */
    public static void shadow(DrawContext ctx, int x, int y, int w, int h, int spread, int color) {
        int c = spread * 2;
        int sx = x - spread, sy = y - spread, sw = w + spread * 2, sh = h + spread * 2;
        if (sw < c * 2 || sh < c * 2) { c = Math.min(sw, sh) / 2; }
        nine(ctx, SHADOW, sx, sy, sw, sh, c, 32, 96, color);
    }

    private static void nine(DrawContext ctx, Identifier tex, int x, int y, int w, int h, int c, int src, int texSize, int color) {
        int mid = texSize - src * 2;
        int iw = w - c * 2, ih = h - c * 2;
        // углы
        part(ctx, tex, x, y, c, c, 0, 0, src, src, texSize, color);
        part(ctx, tex, x + w - c, y, c, c, texSize - src, 0, src, src, texSize, color);
        part(ctx, tex, x, y + h - c, c, c, 0, texSize - src, src, src, texSize, color);
        part(ctx, tex, x + w - c, y + h - c, c, c, texSize - src, texSize - src, src, src, texSize, color);
        if (iw > 0) {
            part(ctx, tex, x + c, y, iw, c, src, 0, mid, src, texSize, color);
            part(ctx, tex, x + c, y + h - c, iw, c, src, texSize - src, mid, src, texSize, color);
        }
        if (ih > 0) {
            part(ctx, tex, x, y + c, c, ih, 0, src, src, mid, texSize, color);
            part(ctx, tex, x + w - c, y + c, c, ih, texSize - src, src, src, mid, texSize, color);
        }
        if (iw > 0 && ih > 0) part(ctx, tex, x + c, y + c, iw, ih, src, src, mid, mid, texSize, color);
    }

    private static void part(DrawContext ctx, Identifier tex, int x, int y, int w, int h, int u, int v, int rw, int rh, int ts, int color) {
        if (w <= 0 || h <= 0) return;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, rw, rh, ts, ts, color);
    }

    // ------------------------------------------------------------------ градиенты

    /** Горизонтальный градиент акцента по скруглённому прямоугольнику (шаг 2 px). */
    public static void accentRect(DrawContext ctx, int x, int y, int w, int h, int r, float alpha) {
        accentRect(ctx, x, y, w, h, r, alpha, 0f, 1f);
    }

    /** То же, но с выбором отрезка градиента (from..to), чтобы соседние элементы переливались единой волной. */
    public static void accentRect(DrawContext ctx, int x, int y, int w, int h, int r, float alpha, float from, float to) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int left = Theme.alpha(Theme.accent(from), alpha);
        int right = Theme.alpha(Theme.accent(to), alpha);
        if (r > 0) {
            corner(ctx, x, y, r, 0, 0, left);
            corner(ctx, x, y + h - r, r, 0, CIRCLE_HALF, left);
            ctx.fill(x, y + r, x + r, y + h - r, left);
            corner(ctx, x + w - r, y, r, CIRCLE_HALF, 0, right);
            corner(ctx, x + w - r, y + h - r, r, CIRCLE_HALF, CIRCLE_HALF, right);
            ctx.fill(x + w - r, y + r, x + w, y + h - r, right);
        }
        int inner = w - r * 2;
        for (int i = 0; i < inner; i += 2) {
            float t = from + (to - from) * ((i + 1f) / Math.max(1, inner));
            int c = Theme.alpha(Theme.accent(t), alpha);
            ctx.fill(x + r + i, y, x + r + Math.min(i + 2, inner), y + h, c);
        }
    }

    /** Вертикальный градиент (сверху вниз). */
    public static void vGradient(DrawContext ctx, int x, int y, int w, int h, int top, int bottom) {
        ctx.fillGradient(x, y, x + w, y + h, top, bottom);
    }

    // ------------------------------------------------------------------ стекло

    /**
     * Панель «жидкое стекло / Aero»: тень, полупрозрачный тёмно-серый фон,
     * глянцевый блик сверху, светлая кромка и тонкая акцентная полоса.
     */
    public static void glassPanel(DrawContext ctx, int x, int y, int w, int h, int r, float alpha, boolean accentEdge) {
        shadow(ctx, x, y, w, h, 8, Theme.argb(0.55f * alpha, 0x000000));
        roundRect(ctx, x, y, w, h, r, Theme.glass(alpha));
        gloss(ctx, x, y, w, h, r, alpha);
        if (accentEdge) accentRect(ctx, x + r, y + h - 2, w - r * 2, 1, 0, 0.9f * alpha);
    }

    /** Блик Aero: светлая верхняя половина и кромка. */
    public static void gloss(DrawContext ctx, int x, int y, int w, int h, int r, float alpha) {
        int half = Math.max(2, h / 2);
        int inset = Math.max(1, r / 2);
        ctx.fillGradient(x + inset, y + 1, x + w - inset, y + half,
                Theme.argb(0.10f * alpha, 0xFFFFFF), Theme.argb(0f, 0xFFFFFF));
        ctx.fill(x + r, y, x + w - r, y + 1, Theme.argb(0.30f * alpha, 0xFFFFFF));
        ctx.fill(x + r, y + h - 1, x + w - r, y + h, Theme.argb(0.25f * alpha, 0x000000));
    }

    // ------------------------------------------------------------------ текст

    public static TextRenderer font() { return MinecraftClient.getInstance().textRenderer; }

    public static int width(String s) { return font().getWidth(s); }

    public static void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(font(), s, x, y, color, false);
    }

    public static void textShadow(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(font(), s, x, y, color, true);
    }

    public static void textCentered(DrawContext ctx, String s, int cx, int y, int color) {
        ctx.drawText(font(), s, cx - width(s) / 2, y, color, false);
    }

    /** Текст, каждая буква которого окрашена переливающимся акцентом. */
    public static void gradientText(DrawContext ctx, String s, int x, int y, float alpha, boolean shadow) {
        TextRenderer f = font();
        int total = Math.max(1, f.getWidth(s));
        int cx = x;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            float t = (cx - x) / (float) total;
            ctx.drawText(f, ch, cx, y, Theme.alpha(Theme.accentText(t), alpha), shadow);
            cx += f.getWidth(ch);
            i += Character.charCount(cp);
        }
    }

    /** Масштабированный градиентный текст (для заголовков). */
    public static void gradientTextScaled(DrawContext ctx, String s, float x, float y, float scale, float alpha, boolean shadow) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        gradientText(ctx, s, 0, 0, alpha, shadow);
        ctx.getMatrices().popMatrix();
    }

    public static void textScaled(DrawContext ctx, String s, float x, float y, float scale, int color, boolean shadow) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(font(), s, 0, 0, color, shadow);
        ctx.getMatrices().popMatrix();
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
