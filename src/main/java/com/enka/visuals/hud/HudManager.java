package com.enka.visuals.hud;

import com.enka.visuals.combat.CombatFx;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.gui.HudEditorScreen;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

/** Все виджеты HUD. Позиции настраиваются в редакторе HUD и хранятся в долях экрана. */
public final class HudManager {
    private HudManager() { }

    public static final List<Widget> WIDGETS = new ArrayList<>();
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    static {
        WIDGETS.add(new Watermark());
        WIDGETS.add(new Stats());
        WIDGETS.add(new Coords());
        WIDGETS.add(new Armor());
        WIDGETS.add(new Keystrokes());
        WIDGETS.add(new Potions());
        WIDGETS.add(new TargetHud());
    }

    /** Вызывается из HudElementRegistry каждый кадр. */
    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (mc.currentScreen instanceof HudEditorScreen) return; // редактор рисует сам
        Anim.frame();
        Keystrokes.pollClicks();
        EnkaConfig c = EnkaConfig.get();
        if (c.hideHudInDebug && mc.getDebugHud().shouldShowDebugHud()) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (Widget w : WIDGETS) {
            if (!w.enabled()) continue;
            int[] p = w.position(sw, sh);
            w.render(ctx, p[0], p[1], false);
        }
    }

    // ================================================================== база
    public abstract static class Widget {
        public final String id;
        public final String name;
        final float defX, defY;
        public int w = 60, h = 16;

        Widget(String id, String name, float defX, float defY) {
            this.id = id; this.name = name; this.defX = defX; this.defY = defY;
        }

        public abstract boolean enabled();

        /** Рисует виджет; preview=true — в редакторе (с примерными данными). Обновляет w/h. */
        public abstract void render(DrawContext ctx, int x, int y, boolean preview);

        public int[] position(int sw, int sh) {
            float[] f = EnkaConfig.get().hudPos.get(id);
            float fx = f != null && f.length == 2 ? f[0] : defX;
            float fy = f != null && f.length == 2 ? f[1] : defY;
            int x = Math.round(fx * sw), y = Math.round(fy * sh);
            x = Math.max(2, Math.min(sw - w - 2, x));
            y = Math.max(2, Math.min(sh - h - 2, y));
            return new int[]{x, y};
        }

        public void setPosition(int x, int y, int sw, int sh) {
            EnkaConfig.get().hudPos.put(id, new float[]{x / (float) sw, y / (float) sh});
        }

        static void pill(DrawContext ctx, int x, int y, int w, int h) {
            RenderUtil.shadow(ctx, x, y, w, h, 5, Theme.argb(0.4f, 0x000000));
            RenderUtil.roundRect(ctx, x, y, w, h, Math.min(7, h / 2), Theme.glass(1f));
            RenderUtil.gloss(ctx, x, y, w, h, Math.min(7, h / 2), 0.9f);
        }
    }

    // ================================================================== водяной знак
    static final class Watermark extends Widget {
        Watermark() { super("watermark", "Водяной знак", 0.006f, 0.01f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudWatermark; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            String time = LocalTime.now().format(HM);
            String brand = "Enka";
            int bw = Math.round(RenderUtil.width(brand) * 1.15f);
            String rest = "  " + time;
            w = 14 + bw + RenderUtil.width(rest) + 8; h = 18;
            pill(ctx, x, y, w, h);
            RenderUtil.circle(ctx, x + 8, y + 9, 3, Theme.accent(0f));
            RenderUtil.gradientTextScaled(ctx, brand, x + 14, y + 5, 1.15f, 1f, false);
            RenderUtil.text(ctx, rest, x + 14 + bw, y + 5, Theme.TEXT_DIM);
            RenderUtil.accentRect(ctx, x + 6, y + h - 2, w - 12, 1, 0, 0.9f);
        }
    }

    // ================================================================== FPS и пинг
    static final class Stats extends Widget {
        Stats() { super("stats", "FPS и пинг", 0.006f, 0.06f); }
        @Override public boolean enabled() { EnkaConfig c = EnkaConfig.get(); return c.hudFps || c.hudPing; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            EnkaConfig c = EnkaConfig.get();
            List<String[]> parts = new ArrayList<>();
            if (c.hudFps || preview) parts.add(new String[]{"FPS", String.valueOf(mc.getCurrentFps())});
            if (c.hudPing || preview) parts.add(new String[]{"Пинг", ping(mc) + " мс"});
            int tw = 0;
            for (String[] p : parts) tw += RenderUtil.width(p[0]) + 4 + RenderUtil.width(p[1]) + 10;
            w = tw + 6; h = 16;
            pill(ctx, x, y, w, h);
            int cx = x + 8;
            for (String[] p : parts) {
                RenderUtil.gradientText(ctx, p[0], cx, y + 4, 1f, false);
                cx += RenderUtil.width(p[0]) + 4;
                RenderUtil.text(ctx, p[1], cx, y + 4, Theme.TEXT);
                cx += RenderUtil.width(p[1]) + 10;
            }
        }
        static int ping(MinecraftClient mc) {
            if (mc.player == null || mc.getNetworkHandler() == null) return 0;
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return e == null ? 0 : e.getLatency();
        }
    }

    // ================================================================== координаты
    static final class Coords extends Widget {
        Coords() { super("coords", "Координаты", 0.006f, 0.105f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudCoords; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            PlayerEntity p = mc.player;
            if (p == null) return;
            String xs = String.valueOf((int) Math.floor(p.getX()));
            String ys = String.valueOf((int) Math.floor(p.getY()));
            String zs = String.valueOf((int) Math.floor(p.getZ()));
            String dir = facing(p.getYaw());
            int lw = RenderUtil.width("X ");
            int tw = lw + RenderUtil.width(xs) + 8 + lw + RenderUtil.width(ys) + 8 + lw + RenderUtil.width(zs) + 10 + RenderUtil.width(dir);
            w = tw + 16; h = 16;
            pill(ctx, x, y, w, h);
            int cx = x + 8;
            String[][] parts = {{"X", xs}, {"Y", ys}, {"Z", zs}};
            for (int i = 0; i < 3; i++) {
                RenderUtil.text(ctx, parts[i][0], cx, y + 4, Theme.accentText(i / 3f));
                cx += lw;
                RenderUtil.text(ctx, parts[i][1], cx, y + 4, Theme.TEXT);
                cx += RenderUtil.width(parts[i][1]) + 8;
            }
            cx += 2;
            RenderUtil.text(ctx, dir, cx, y + 4, Theme.TEXT_DIM);
        }
        static String facing(float yaw) {
            float y = ((yaw % 360) + 360) % 360;
            int i = Math.round(y / 90f) & 3;
            return switch (i) { case 0 -> "Юг +Z"; case 1 -> "Запад −X"; case 2 -> "Север −Z"; default -> "Восток +X"; };
        }
    }

    // ================================================================== броня
    static final class Armor extends Widget {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        Armor() { super("armor", "Броня", 0.006f, 0.42f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudArmor; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            int row = 18;
            w = 64; h = SLOTS.length * row + 6;
            pill(ctx, x, y, w, h);
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
                int iy = y + 3 + i * row;
                if (st.isEmpty()) {
                    RenderUtil.roundRect(ctx, x + 5, iy + 1, 16, 16, 4, Theme.argb(0.06f, 0xFFFFFF));
                    RenderUtil.text(ctx, "—", x + 26, iy + 5, Theme.TEXT_MUTED);
                    continue;
                }
                ctx.drawItem(st, x + 5, iy + 1);
                if (st.isDamageable() && st.getMaxDamage() > 0) {
                    float k = 1f - st.getDamage() / (float) st.getMaxDamage();
                    int col = Theme.lerp(0xFFE5484D, 0xFF5BD68A, k);
                    RenderUtil.text(ctx, Math.round(k * 100) + "%", x + 26, iy + 2, col);
                    RenderUtil.roundRect(ctx, x + 26, iy + 12, 32, 3, 1, Theme.argb(0.12f, 0xFFFFFF));
                    int bw = Math.max(2, Math.round(32 * k));
                    RenderUtil.accentRect(ctx, x + 26, iy + 12, bw, 3, 1, 1f, 0f, k);
                } else if (st.getCount() > 1) {
                    RenderUtil.text(ctx, "x" + st.getCount(), x + 26, iy + 5, Theme.TEXT);
                } else {
                    RenderUtil.text(ctx, "∞", x + 26, iy + 5, Theme.TEXT_DIM);
                }
            }
        }
    }

    // ================================================================== клавиши
    static final class Keystrokes extends Widget {
        private static final Deque<Long> LMB = new ArrayDeque<>(), RMB = new ArrayDeque<>();
        private static boolean lastL, lastR;
        private static final float[] anim = new float[7];
        Keystrokes() { super("keys", "Клавиши", 0.006f, 0.72f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudKeystrokes; }

        static void pollClicks() {
            MinecraftClient mc = MinecraftClient.getInstance();
            long win = mc.getWindow().getHandle();
            boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS && mc.currentScreen == null;
            boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS && mc.currentScreen == null;
            long now = Util.getMeasuringTimeMs();
            if (l && !lastL) LMB.addLast(now);
            if (r && !lastR) RMB.addLast(now);
            lastL = l; lastR = r;
            while (!LMB.isEmpty() && now - LMB.peekFirst() > 1000) LMB.pollFirst();
            while (!RMB.isEmpty() && now - RMB.peekFirst() > 1000) RMB.pollFirst();
        }

        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            int k = 20, g = 2;
            w = k * 3 + g * 2; h = k * 2 + g + 14 + g + k + g;
            boolean[] st = {
                    mc.options.forwardKey.isPressed(), mc.options.leftKey.isPressed(), mc.options.backKey.isPressed(),
                    mc.options.rightKey.isPressed(), mc.options.jumpKey.isPressed(), lastL, lastR};
            for (int i = 0; i < st.length; i++) anim[i] = Anim.to(anim[i], st[i] ? 1f : 0f, 22f);
            key(ctx, x + k + g, y, k, k, "W", anim[0], 0.33f);
            key(ctx, x, y + k + g, k, k, "A", anim[1], 0f);
            key(ctx, x + k + g, y + k + g, k, k, "S", anim[2], 0.33f);
            key(ctx, x + (k + g) * 2, y + k + g, k, k, "D", anim[3], 0.66f);
            int sy = y + (k + g) * 2;
            key(ctx, x, sy, w, 14, "▬▬▬", anim[4], 0f);
            int my = sy + 14 + g, hw = (w - g) / 2;
            key(ctx, x, my, hw, k, "ЛКМ " + LMB.size(), anim[5], 0.1f);
            key(ctx, x + hw + g, my, w - hw - g, k, "ПКМ " + RMB.size(), anim[6], 0.6f);
        }

        private static void key(DrawContext ctx, int x, int y, int w, int h, String s, float a, float pos) {
            RenderUtil.shadow(ctx, x, y, w, h, 4, Theme.argb(0.35f, 0x000000));
            RenderUtil.roundRect(ctx, x, y, w, h, 6, Theme.glass(1f));
            if (a > 0.01f) RenderUtil.accentRect(ctx, x, y, w, h, 6, 0.75f * a, pos, pos + 0.25f);
            RenderUtil.gloss(ctx, x, y, w, h, 6, 0.9f);
            int col = Theme.lerp(Theme.TEXT_DIM, 0xFFFFFFFF, a);
            RenderUtil.textCentered(ctx, s, x + w / 2, y + (h - 8) / 2, col);
        }
    }

    // ================================================================== зелья
    static final class Potions extends Widget {
        Potions() { super("potions", "Эффекты", 0.80f, 0.30f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudPotions; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            Collection<StatusEffectInstance> list = mc.player.getStatusEffects();
            List<String[]> rows = new ArrayList<>();
            for (StatusEffectInstance e : list) {
                String name = e.getEffectType().value().getName().getString() + roman(e.getAmplifier());
                rows.add(new String[]{name, time(e)});
            }
            if (rows.isEmpty()) {
                if (!preview) { w = 80; h = 16; return; }
                rows.add(new String[]{"Скорость II", "1:30"});
                rows.add(new String[]{"Сила", "0:45"});
            }
            int maxW = 0;
            for (String[] r : rows) maxW = Math.max(maxW, RenderUtil.width(r[0]) + 12 + RenderUtil.width(r[1]));
            w = maxW + 20; h = rows.size() * 14 + 6;
            pill(ctx, x, y, w, h);
            for (int i = 0; i < rows.size(); i++) {
                int ry = y + 4 + i * 14;
                RenderUtil.circle(ctx, x + 7, ry + 4, 2, Theme.accent(i / (float) Math.max(1, rows.size())));
                RenderUtil.text(ctx, rows.get(i)[0], x + 13, ry, Theme.TEXT);
                String t = rows.get(i)[1];
                RenderUtil.text(ctx, t, x + w - 7 - RenderUtil.width(t), ry, Theme.TEXT_DIM);
            }
        }
        static String time(StatusEffectInstance e) {
            if (e.isInfinite()) return "∞";
            int s = e.getDuration() / 20;
            return (s / 60) + ":" + String.format("%02d", s % 60);
        }
        static String roman(int amp) {
            String[] r = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
            return amp >= 0 && amp < r.length ? r[amp] : " " + (amp + 1);
        }
    }

    // ================================================================== цель
    static final class TargetHud extends Widget {
        private float hp = -1, fade;
        private LivingEntity last;
        TargetHud() { super("target", "Цель", 0.54f, 0.56f); }
        @Override public boolean enabled() { return EnkaConfig.get().hudTarget; }
        @Override public void render(DrawContext ctx, int x, int y, boolean preview) {
            LivingEntity t = CombatFx.currentTarget();
            if (t != null) last = t;
            fade = Anim.to(fade, (t != null || preview) ? 1f : 0f, 10f);
            w = 130; h = 38;
            LivingEntity e = t != null ? t : last;
            if (fade < 0.02f || (e == null && !preview)) return;
            String name = e != null ? e.getName().getString() : "Противник";
            float health = e != null ? e.getHealth() : 14f;
            float max = e != null ? Math.max(1f, e.getMaxHealth()) : 20f;
            float abs = e != null ? e.getAbsorptionAmount() : 0f;
            float k = Math.max(0f, Math.min(1f, health / max));
            hp = hp < 0 ? k : Anim.to(hp, k, 8f);
            float a = fade;
            RenderUtil.shadow(ctx, x, y, w, h, 7, Theme.argb(0.45f * a, 0x000000));
            RenderUtil.roundRect(ctx, x, y, w, h, 10, Theme.glass(a));
            RenderUtil.gloss(ctx, x, y, w, h, 10, a);
            // аватар — буква на градиенте
            RenderUtil.accentRect(ctx, x + 5, y + 5, 28, 28, 8, a);
            RenderUtil.gloss(ctx, x + 5, y + 5, 28, 28, 8, a);
            String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            RenderUtil.textScaled(ctx, letter, x + 19 - RenderUtil.width(letter), y + 11, 2f, Theme.alpha(0xFFFFFFFF, a), true);
            String nm = name.length() > 15 ? name.substring(0, 14) + "…" : name;
            RenderUtil.text(ctx, nm, x + 38, y + 6, Theme.alpha(Theme.TEXT, a));
            String hs = String.format("%.1f", health + abs) + " ❤";
            RenderUtil.text(ctx, hs, x + w - 6 - RenderUtil.width(hs), y + 6, Theme.alpha(Theme.TEXT_DIM, a));
            int bx = x + 38, by = y + 22, bw = w - 44;
            RenderUtil.roundRect(ctx, bx, by, bw, 6, 3, Theme.argb(0.12f * a, 0xFFFFFF));
            int fw = Math.max(6, Math.round(bw * hp));
            RenderUtil.accentRect(ctx, bx, by, fw, 6, 3, a, 0f, hp);
            if (abs > 0) {
                int aw = Math.round(bw * Math.min(1f, abs / max));
                RenderUtil.roundRect(ctx, bx, by + 7, aw, 2, 1, Theme.argb(0.8f * a, 0xFFD54F));
            }
        }
    }
}
