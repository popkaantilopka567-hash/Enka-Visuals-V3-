package com.enka.visuals.gui;

import com.enka.visuals.Sounds;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.hud.HudManager;
import com.enka.visuals.hud.HudManager.Widget;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Перетаскивание виджетов HUD мышью. Привязка к центру экрана. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private Widget dragging;
    private int offX, offY;
    private double mouseX, mouseY;
    private boolean snapX, snapY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Редактор HUD"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // без размытия — чтобы видеть игру под виджетами
        ctx.fill(0, 0, width, height, Theme.argb(0.35f, 0x000000));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Anim.frame();
        mouseX = mx; mouseY = my;
        snapX = snapY = false;
        if (dragging != null) {
            int nx = mx - offX, ny = my - offY;
            int cx = width / 2 - dragging.w / 2, cy = height / 2 - dragging.h / 2;
            if (Math.abs(nx - cx) < 5) { nx = cx; snapX = true; }
            if (Math.abs(ny - cy) < 5) { ny = cy; snapY = true; }
            nx = Math.max(2, Math.min(width - dragging.w - 2, nx));
            ny = Math.max(2, Math.min(height - dragging.h - 2, ny));
            dragging.setPosition(nx, ny, width, height);
        }
        if (snapX) ctx.fill(width / 2, 0, width / 2 + 1, height, Theme.alpha(Theme.accent(0.2f), 0.7f));
        if (snapY) ctx.fill(0, height / 2, width, height / 2 + 1, Theme.alpha(Theme.accent(0.6f), 0.7f));

        for (Widget w : HudManager.WIDGETS) {
            if (!w.enabled()) continue;
            int[] p = w.position(width, height);
            w.render(ctx, p[0], p[1], true);
            boolean hov = RenderUtil.inside(mx, my, p[0], p[1], w.w, w.h) || w == dragging;
            int border = hov ? Theme.alpha(Theme.accent(0.3f), 0.9f) : Theme.argb(0.25f, 0xFFFFFF);
            ctx.fill(p[0] - 1, p[1] - 1, p[0] + w.w + 1, p[1], border);
            ctx.fill(p[0] - 1, p[1] + w.h, p[0] + w.w + 1, p[1] + w.h + 1, border);
            ctx.fill(p[0] - 1, p[1], p[0], p[1] + w.h, border);
            ctx.fill(p[0] + w.w, p[1], p[0] + w.w + 1, p[1] + w.h, border);
            if (hov) RenderUtil.text(ctx, w.name, p[0], p[1] - 11, Theme.TEXT);
        }

        String hint = "Перетаскивай виджеты мышью  •  Esc — сохранить и выйти";
        int hw = RenderUtil.width(hint) + 20;
        RenderUtil.glassPanel(ctx, width / 2 - hw / 2, height - 28, hw, 18, 9, 1f, true);
        RenderUtil.textCentered(ctx, hint, width / 2, height - 23, Theme.TEXT);
    }

    @Override
    public void mouseMoved(double x, double y) { mouseX = x; mouseY = y; super.mouseMoved(x, y); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = HudManager.WIDGETS.size() - 1; i >= 0; i--) {
                Widget w = HudManager.WIDGETS.get(i);
                if (!w.enabled()) continue;
                int[] p = w.position(width, height);
                if (RenderUtil.inside(mouseX, mouseY, p[0], p[1], w.w, w.h)) {
                    dragging = w;
                    offX = (int) mouseX - p[0];
                    offY = (int) mouseY - p[1];
                    Sounds.click();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) { dragging = null; EnkaConfig.save(); }
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        EnkaConfig.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
