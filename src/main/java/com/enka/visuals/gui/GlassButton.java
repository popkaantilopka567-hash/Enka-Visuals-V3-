package com.enka.visuals.gui;

import com.enka.visuals.Sounds;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.gui.DrawContext;

/** Стеклянная кнопка: подсвечивается при наведении, звучит при наведении и нажатии. */
public class GlassButton {
    public int x, y, w, h;
    public String label;
    public String icon;
    private final Runnable action;
    private float hover;
    private float press;
    private boolean wasHovered;

    public GlassButton(String icon, String label, Runnable action) {
        this.icon = icon;
        this.label = label;
        this.action = action;
    }

    public GlassButton at(int x, int y, int w, int h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        return this;
    }

    public void render(DrawContext ctx, int mx, int my, float alpha) {
        boolean hovered = RenderUtil.inside(mx, my, x, y, w, h) && alpha > 0.9f;
        if (hovered && !wasHovered) Sounds.hover();
        wasHovered = hovered;
        hover = Anim.to(hover, hovered ? 1f : 0f, 14f);
        press = Anim.to(press, 0f, 10f);

        int lift = Math.round(hover * 1.5f);
        int by = y - lift;
        int r = Math.min(h / 2, 9);

        // свечение под кнопкой
        if (hover > 0.01f) {
            RenderUtil.shadow(ctx, x, by, w, h, 10, Theme.alpha(Theme.accent(0.2f), 0.55f * hover * alpha));
        } else {
            RenderUtil.shadow(ctx, x, by, w, h, 6, Theme.argb(0.45f * alpha, 0x000000));
        }
        RenderUtil.roundRect(ctx, x, by, w, h, r, Theme.glass(alpha * (0.85f + 0.15f * hover)));
        if (hover > 0.01f) RenderUtil.accentRect(ctx, x, by, w, h, r, (0.28f + 0.22f * press) * hover * alpha);
        RenderUtil.gloss(ctx, x, by, w, h, r, alpha * (0.8f + 0.6f * hover));

        int textColor = Theme.alpha(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, 0.5f + hover * 0.5f), alpha);
        String full = icon == null || icon.isEmpty() ? label : icon + "  " + label;
        int ty = by + (h - 8) / 2;
        RenderUtil.textCentered(ctx, full, x + w / 2, ty, textColor);
    }

    /** @return true, если кнопка была нажата. */
    public boolean click(double mx, double my) {
        if (!RenderUtil.inside(mx, my, x, y - 2, w, h + 2)) return false;
        press = 1f;
        Sounds.click();
        action.run();
        return true;
    }
}
