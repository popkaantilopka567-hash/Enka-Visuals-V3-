package com.enka.visuals.gui;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Главное меню Enka: размытая панорама, приветствие с ником и часы ПК. */
public class EnkaTitleScreen extends Screen {
    private static final Locale RU = Locale.forLanguageTag("ru-RU");
    private static final DateTimeFormatter TIME24 = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TIME12 = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM", RU);

    private final List<GlassButton> buttons = new ArrayList<>();
    private float intro;
    private double mouseX, mouseY;

    public EnkaTitleScreen() {
        super(Text.literal("Enka Visuals"));
    }

    @Override
    protected void init() {
        buttons.clear();
        buttons.add(new GlassButton("◆", "Одиночная игра", () -> client.setScreen(new SelectWorldScreen(this))));
        buttons.add(new GlassButton("◈", "Сетевая игра", () -> client.setScreen(new MultiplayerScreen(this))));
        buttons.add(new GlassButton("✦", "Enka Visuals", () -> client.setScreen(new EnkaSettingsScreen(this))));
        buttons.add(new GlassButton("⚙", "Настройки", () -> client.setScreen(new OptionsScreen(this, client.options))));
        buttons.add(new GlassButton("⏻", "Выход", () -> client.scheduleStop()));
        layout();
    }

    private void layout() {
        int bw = Math.min(220, width - 40), bh = 24, gap = 7;
        int total = buttons.size() * bh + (buttons.size() - 1) * gap;
        int y0 = Math.max(height / 2 - total / 2 + 22, 110);
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).at(width / 2 - bw / 2, y0 + i * (bh + gap), bw, bh);
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Anim.frame();
        mouseX = mx; mouseY = my;
        intro = Anim.to(intro, 1f, 4.5f);
        float a = Anim.easeOutCubic(intro);

        // затемнение поверх размытой панорамы (сама панорама и блюр — ванильный фон)
        ctx.fillGradient(0, 0, width, height, Theme.argb(0.25f, 0x050507), Theme.argb(0.65f, 0x050507));

        // приветствие
        String nick = client.getSession().getUsername();
        String hello = "Здравствуйте, " + nick + "!";
        float scale = width < 420 ? 1.6f : 2.2f;
        float tw = RenderUtil.width(hello) * scale;
        float slide = (1f - a) * -14f;
        RenderUtil.gradientTextScaled(ctx, hello, width / 2f - tw / 2f, 34 + slide, scale, a, true);

        LocalDateTime now = LocalDateTime.now();
        String time = now.format(EnkaConfig.get().clock24h ? TIME24 : TIME12);
        String date = capitalize(now.format(DATE));
        float ts = 1.35f;
        float timeW = RenderUtil.width(time) * ts;
        RenderUtil.textScaled(ctx, time, width / 2f - timeW / 2f, 34 + 9 * scale + 8 + slide, ts, Theme.alpha(Theme.TEXT, a), true);
        RenderUtil.textCentered(ctx, date, width / 2, Math.round(34 + 9 * scale + 8 + 9 * ts + 5 + slide), Theme.alpha(Theme.TEXT_DIM, a));

        // стеклянная подложка под кнопками
        if (!buttons.isEmpty()) {
            GlassButton f = buttons.get(0), l = buttons.get(buttons.size() - 1);
            int pad = 10;
            int py = f.y - pad + Math.round((1f - a) * 20f);
            RenderUtil.glassPanel(ctx, f.x - pad, py, f.w + pad * 2, (l.y + l.h) - f.y + pad * 2, 14, a * 0.9f, true);
        }
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0, (1f - a) * 20f);
        for (GlassButton b : buttons) b.render(ctx, mx, my - Math.round((1f - a) * 20f), a);
        ctx.getMatrices().popMatrix();

        RenderUtil.text(ctx, "Enka Visuals 1.0", 6, height - 12, Theme.alpha(Theme.TEXT_MUTED, a));
        String ver = "Minecraft " + FabricLoader.getInstance().getModContainer("minecraft")
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        RenderUtil.text(ctx, ver, width - RenderUtil.width(ver) - 6, height - 12, Theme.alpha(Theme.TEXT_MUTED, a));
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x; mouseY = y;
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 && intro > 0.9f) {
            for (GlassButton b : buttons) if (b.click(mouseX, mouseY)) return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean shouldPause() { return false; }
}
