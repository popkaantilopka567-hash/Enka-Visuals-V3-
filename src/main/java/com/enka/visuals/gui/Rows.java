package com.enka.visuals.gui;

import com.enka.visuals.Sounds;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.gui.DrawContext;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Строки настроек: заголовки, переключатели, слайдеры, выбор, цвет, кнопки. */
public final class Rows {
    private Rows() { }

    public abstract static class Row {
        public final String label;
        public BooleanSupplier visible = () -> true;
        protected float hover;
        private boolean wasHovered;

        Row(String label) { this.label = label; }

        public int height() { return 22; }

        public Row when(BooleanSupplier v) { this.visible = v; return this; }

        /** Отрисовка строки в прямоугольнике (x, y, w). */
        public void render(DrawContext ctx, int x, int y, int w, int mx, int my, boolean active) {
            boolean h = active && RenderUtil.inside(mx, my, x, y, w, height()) && interactive();
            if (h && !wasHovered) Sounds.hover();
            wasHovered = h;
            hover = Anim.to(hover, h ? 1f : 0f, 16f);
            if (interactive()) {
                RenderUtil.roundRect(ctx, x, y + 1, w, height() - 2, 6, Theme.argb(0.035f + 0.05f * hover, 0xFFFFFF));
            }
            draw(ctx, x, y, w, mx, my);
        }

        protected abstract void draw(DrawContext ctx, int x, int y, int w, int mx, int my);

        protected boolean interactive() { return true; }

        /** @return true, если строка обработала клик. */
        public boolean click(double mx, double my, int x, int y, int w, int button) { return false; }

        public void drag(double mx, int x, int w) { }

        public void release() { }

        protected void label(DrawContext ctx, int x, int y) {
            RenderUtil.text(ctx, label, x + 8, y + (height() - 8) / 2, Theme.TEXT);
        }
    }

    // ------------------------------------------------------------------ заголовок секции
    public static class Section extends Row {
        public Section(String label) { super(label); }
        @Override public int height() { return 18; }
        @Override protected boolean interactive() { return false; }
        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            RenderUtil.gradientText(ctx, label.toUpperCase(), x + 4, y + 7, 1f, false);
            int lx = x + 10 + RenderUtil.width(label.toUpperCase());
            ctx.fill(lx, y + 11, x + w - 4, y + 12, Theme.argb(0.08f, 0xFFFFFF));
        }
    }

    // ------------------------------------------------------------------ переключатель
    public static class Toggle extends Row {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private float knob;

        public Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(label); this.get = get; this.set = set; this.knob = get.getAsBoolean() ? 1f : 0f;
        }

        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            label(ctx, x, y);
            boolean on = get.getAsBoolean();
            knob = Anim.to(knob, on ? 1f : 0f, 18f);
            int tw = 26, th = 14, tx = x + w - tw - 8, ty = y + (height() - th) / 2;
            RenderUtil.roundRect(ctx, tx, ty, tw, th, 7, Theme.argb(0.9f, 0x3A3A40));
            if (knob > 0.01f) RenderUtil.accentRect(ctx, tx, ty, tw, th, 7, knob);
            RenderUtil.gloss(ctx, tx, ty, tw, th, 7, 0.8f);
            int kx = Math.round(tx + 7 + knob * (tw - 14));
            RenderUtil.circle(ctx, kx, ty + 7, 5, 0xFFFFFFFF);
        }

        @Override public boolean click(double mx, double my, int x, int y, int w, int button) {
            set.accept(!get.getAsBoolean());
            Sounds.click();
            return true;
        }
    }

    // ------------------------------------------------------------------ слайдер
    public static class Slider extends Row {
        private final double min, max, step;
        private final Supplier<Double> get;
        private final Consumer<Double> set;
        private final DoubleFunction<String> fmt;
        private boolean dragging;
        private float shown = -1;
        private int lastStepIndex = Integer.MIN_VALUE;

        public Slider(String label, double min, double max, double step, Supplier<Double> get, Consumer<Double> set, DoubleFunction<String> fmt) {
            super(label); this.min = min; this.max = max; this.step = step; this.get = get; this.set = set; this.fmt = fmt;
        }

        private int trackW(int w) { return Math.min(120, w / 2 - 10); }
        private int trackX(int x, int w) { return x + w - trackW(w) - 10; }

        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            label(ctx, x, y);
            int tw = trackW(w), tx = trackX(x, w), ty = y + height() / 2 - 2;
            if (dragging) drag(mx, x, w);
            float k = (float) ((get.get() - min) / (max - min));
            shown = shown < 0 ? k : Anim.to(shown, k, 22f);
            RenderUtil.roundRect(ctx, tx, ty, tw, 4, 2, Theme.argb(0.9f, 0x3A3A40));
            int fw = Math.round(tw * shown);
            if (fw > 0) RenderUtil.accentRect(ctx, tx, ty, Math.max(4, fw), 4, 2, 1f, 0f, shown);
            int kx = tx + fw;
            if (hover > 0.01f || dragging) RenderUtil.glow(ctx, kx, ty + 2, 10, Theme.alpha(Theme.accent(shown), 0.5f * Math.max(hover, dragging ? 1 : 0)));
            RenderUtil.circle(ctx, kx, ty + 2, 5, 0xFFFFFFFF);
            String v = fmt.apply(get.get());
            RenderUtil.text(ctx, v, tx - RenderUtil.width(v) - 8, y + (height() - 8) / 2, Theme.TEXT_DIM);
        }

        @Override public boolean click(double mx, double my, int x, int y, int w, int button) {
            if (button != 0) return false;
            dragging = true;
            drag(mx, x, w);
            return true;
        }

        @Override public void drag(double mx, int x, int w) {
            int tw = trackW(w), tx = trackX(x, w);
            double k = Math.max(0, Math.min(1, (mx - tx) / tw));
            double v = min + (max - min) * k;
            v = Math.round(v / step) * step;
            v = Math.max(min, Math.min(max, v));
            int idx = (int) Math.round((v - min) / step);
            if (idx != lastStepIndex && lastStepIndex != Integer.MIN_VALUE && EnkaConfig.get().menuSounds) {
                Sounds.play(Sounds.HOVER, EnkaConfig.get().menuVolume * 0.35f, 1.4f);
            }
            lastStepIndex = idx;
            set.accept(v);
        }

        @Override public void release() { dragging = false; lastStepIndex = Integer.MIN_VALUE; }
    }

    // ------------------------------------------------------------------ выбор из списка
    public static class Choice<E extends Enum<E> & EnkaConfig.Named> extends Row {
        private final E[] values;
        private final Supplier<E> get;
        private final Consumer<E> set;
        private float flash;

        public Choice(String label, E[] values, Supplier<E> get, Consumer<E> set) {
            super(label); this.values = values; this.get = get; this.set = set;
        }

        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            label(ctx, x, y);
            flash = Anim.to(flash, 0f, 8f);
            String v = get.get().label();
            int pw = Math.max(70, RenderUtil.width(v) + 30), ph = 15;
            int px = x + w - pw - 8, py = y + (height() - ph) / 2;
            RenderUtil.roundRect(ctx, px, py, pw, ph, 7, Theme.argb(0.9f, 0x2C2C32));
            if (hover > 0.01f || flash > 0.01f) RenderUtil.accentRect(ctx, px, py, pw, ph, 7, 0.35f * Math.max(hover, flash));
            RenderUtil.gloss(ctx, px, py, pw, ph, 7, 0.7f);
            RenderUtil.text(ctx, "‹", px + 5, py + 4, Theme.TEXT_DIM);
            RenderUtil.text(ctx, "›", px + pw - 9, py + 4, Theme.TEXT_DIM);
            RenderUtil.textCentered(ctx, v, px + pw / 2, py + 4, Theme.TEXT);
        }

        @Override public boolean click(double mx, double my, int x, int y, int w, int button) {
            E cur = get.get();
            int dir = button == 1 ? -1 : 1;
            int i = (cur.ordinal() + dir + values.length) % values.length;
            set.accept(values[i]);
            flash = 1f;
            Sounds.click();
            return true;
        }
    }

    // ------------------------------------------------------------------ цвет (оттенок + насыщенность)
    public static class ColorRow extends Row {
        private final IntSupplier get;
        private final IntConsumer set;
        private int dragging = -1;

        public ColorRow(String label, IntSupplier get, IntConsumer set) {
            super(label); this.get = get; this.set = set;
        }

        @Override public int height() { return 40; }

        private int barX(int x, int w) { return x + w - 130; }

        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            RenderUtil.text(ctx, label, x + 8, y + 8, Theme.TEXT);
            int col = get.getAsInt() | 0xFF000000;
            RenderUtil.roundRect(ctx, x + 8, y + 21, 26, 12, 5, col);
            RenderUtil.gloss(ctx, x + 8, y + 21, 26, 12, 5, 1f);
            String hex = String.format("#%06X", col & 0xFFFFFF);
            RenderUtil.text(ctx, hex, x + 40, y + 23, Theme.TEXT_DIM);
            if (dragging >= 0) drag(mx, x, w);
            float[] hsv = Theme.toHsv(col);
            int bx = barX(x, w), bw = 120;
            // оттенок
            for (int i = 0; i < bw; i += 2) ctx.fill(bx + i, y + 8, bx + i + 2, y + 14, Theme.hsv(i / (float) bw, 1f, 1f));
            RenderUtil.circle(ctx, bx + Math.round(hsv[0] * bw), y + 11, 4, 0xFFFFFFFF);
            // насыщенность
            for (int i = 0; i < bw; i += 2) ctx.fill(bx + i, y + 24, bx + i + 2, y + 30, Theme.hsv(hsv[0], i / (float) bw, Math.max(0.35f, hsv[2])));
            RenderUtil.circle(ctx, bx + Math.round(hsv[1] * bw), y + 27, 4, 0xFFFFFFFF);
        }

        @Override public boolean click(double mx, double my, int x, int y, int w, int button) {
            int bx = barX(x, w);
            if (mx < bx - 6) return false;
            dragging = my < y + 20 ? 0 : 1;
            drag(mx, x, w);
            Sounds.click();
            return true;
        }

        @Override public void drag(double mx, int x, int w) {
            if (dragging < 0) return;
            int bx = barX(x, w);
            float k = (float) Math.max(0, Math.min(1, (mx - bx) / 120.0));
            float[] hsv = Theme.toHsv(get.getAsInt());
            float v = Math.max(0.35f, hsv[2]);
            if (dragging == 0) set.accept(Theme.hsv(Math.min(0.999f, k), Math.max(0.15f, hsv[1]), v));
            else set.accept(Theme.hsv(hsv[0], k, v));
        }

        @Override public void release() { dragging = -1; }
    }

    // ------------------------------------------------------------------ кнопка
    public static class Button extends Row {
        private final Runnable action;
        private float flash;

        public Button(String label, Runnable action) { super(label); this.action = action; }

        @Override protected void draw(DrawContext ctx, int x, int y, int w, int mx, int my) {
            flash = Anim.to(flash, 0f, 6f);
            int bw = Math.max(90, RenderUtil.width(label) + 24), bh = 16;
            int bx = x + w - bw - 8, by = y + (height() - bh) / 2;
            RenderUtil.roundRect(ctx, bx, by, bw, bh, 8, Theme.argb(0.9f, 0x2C2C32));
            RenderUtil.accentRect(ctx, bx, by, bw, bh, 8, 0.25f + 0.35f * Math.max(hover, flash));
            RenderUtil.gloss(ctx, bx, by, bw, bh, 8, 0.8f);
            RenderUtil.textCentered(ctx, label, bx + bw / 2, by + 4, Theme.TEXT);
        }

        @Override public boolean click(double mx, double my, int x, int y, int w, int button) {
            flash = 1f;
            Sounds.click();
            action.run();
            return true;
        }
    }
}
