package com.enka.visuals.gui;

import com.enka.visuals.Sounds;
import com.enka.visuals.combat.CombatFx;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.config.EnkaConfig.*;
import com.enka.visuals.gui.Rows.*;
import com.enka.visuals.render.Anim;
import com.enka.visuals.render.RenderUtil;
import com.enka.visuals.render.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Меню настроек Enka Visuals (Right Shift). */
public class EnkaSettingsScreen extends Screen {
    private record Category(String icon, String name, List<Row> rows) { }

    private final Screen parent;
    private final List<Category> categories = new ArrayList<>();
    private static int selected = 0;
    private float pill = -1;
    private float open;
    private float scroll, scrollTarget;
    private double mouseX, mouseY;
    private Row dragging;
    private final List<GlassButton> footer = new ArrayList<>();

    // геометрия окна
    private int wx, wy, ww, wh;
    private static final int SIDEBAR = 112;
    private static final int HEADER = 30;
    private static final int FOOTER = 30;

    public EnkaSettingsScreen(Screen parent) {
        super(Text.literal("Enka Visuals"));
        this.parent = parent;
        build();
    }

    private static String pct(double v) { return Math.round(v * 100) + "%"; }
    private static String f1(double v) { return String.format("%.1f", v); }
    private static String f2(double v) { return String.format("%.2f", v); }

    private void build() {
        EnkaConfig c = EnkaConfig.get();

        List<Row> hud = new ArrayList<>();
        hud.add(new Section("Виджеты"));
        hud.add(new Toggle("Водяной знак и время", () -> c.hudWatermark, v -> c.hudWatermark = v));
        hud.add(new Toggle("FPS", () -> c.hudFps, v -> c.hudFps = v));
        hud.add(new Toggle("Пинг", () -> c.hudPing, v -> c.hudPing = v));
        hud.add(new Toggle("Координаты", () -> c.hudCoords, v -> c.hudCoords = v));
        hud.add(new Toggle("Броня и прочность", () -> c.hudArmor, v -> c.hudArmor = v));
        hud.add(new Toggle("Клавиши и мышь (CPS)", () -> c.hudKeystrokes, v -> c.hudKeystrokes = v));
        hud.add(new Toggle("Эффекты зелий", () -> c.hudPotions, v -> c.hudPotions = v));
        hud.add(new Toggle("Информация о цели", () -> c.hudTarget, v -> c.hudTarget = v));
        hud.add(new Section("Поведение"));
        hud.add(new Toggle("Скрывать при F3", () -> c.hideHudInDebug, v -> c.hideHudInDebug = v));
        hud.add(new Button("Редактор HUD", () -> client.setScreen(new HudEditorScreen(this))));
        hud.add(new Button("Сбросить позиции", () -> c.hudPos.clear()));

        List<Row> cross = new ArrayList<>();
        cross.add(new Section("Кастомный прицел"));
        cross.add(new Toggle("Включить", () -> c.crosshair, v -> c.crosshair = v));
        cross.add(new Choice<>("Форма", CrosshairStyle.values(), () -> c.crosshairStyle, v -> c.crosshairStyle = v));
        cross.add(new Slider("Размер", 1, 12, 0.5, () -> (double) c.chSize, v -> c.chSize = v.floatValue(), Rows_f1()));
        cross.add(new Slider("Зазор", 0, 8, 0.5, () -> (double) c.chGap, v -> c.chGap = v.floatValue(), Rows_f1()));
        cross.add(new Slider("Толщина", 0.5, 4, 0.5, () -> (double) c.chThickness, v -> c.chThickness = v.floatValue(), Rows_f1()));
        cross.add(new Toggle("Обводка", () -> c.chOutline, v -> c.chOutline = v));
        cross.add(new Toggle("Динамика от перезарядки", () -> c.chDynamic, v -> c.chDynamic = v));
        cross.add(new Choice<>("Цвет", ColorSource.values(), () -> c.chColor, v -> c.chColor = v));

        List<Row> combat = new ArrayList<>();
        combat.add(new Section("Звук убийства"));
        combat.add(new Toggle("Включить", () -> c.killSound, v -> c.killSound = v));
        combat.add(new Choice<>("Звук", KillSound.values(), () -> c.killSoundType, v -> { c.killSoundType = v; CombatFx.playKill(); }));
        combat.add(new Slider("Громкость", 0, 1, 0.05, () -> (double) c.killVolume, v -> c.killVolume = v.floatValue(), EnkaSettingsScreen::pct));
        combat.add(new Section("Звук крита"));
        combat.add(new Toggle("Включить", () -> c.critSound, v -> c.critSound = v));
        combat.add(new Choice<>("Звук", CritSound.values(), () -> c.critSoundType, v -> { c.critSoundType = v; CombatFx.playCrit(); }));
        combat.add(new Slider("Громкость", 0, 1, 0.05, () -> (double) c.critVolume, v -> c.critVolume = v.floatValue(), EnkaSettingsScreen::pct));
        combat.add(new Section("Эффекты удара"));
        combat.add(new Toggle("Партиклы при ударе", () -> c.hitEffects, v -> c.hitEffects = v));
        combat.add(new Choice<>("Вид", ParticleStyle.values(), () -> c.hitStyle, v -> c.hitStyle = v));
        combat.add(new Slider("Количество", 2, 30, 1, () -> (double) c.hitCount, v -> c.hitCount = v.floatValue(), v -> String.valueOf((int) v)));
        combat.add(new Slider("Размер", 0.4, 2.5, 0.1, () -> (double) c.hitSize, v -> c.hitSize = v.floatValue(), EnkaSettingsScreen::f1));
        combat.add(new Toggle("Доп. вспышка на крите", () -> c.critParticles, v -> c.critParticles = v));
        combat.add(new Section("Маркер цели"));
        combat.add(new Toggle("Включить", () -> c.targetMarker, v -> c.targetMarker = v));
        combat.add(new Choice<>("Стиль", MarkerStyle.values(), () -> c.markerStyle, v -> c.markerStyle = v));
        combat.add(new Slider("Размер", 0.5, 2, 0.1, () -> (double) c.markerSize, v -> c.markerSize = v.floatValue(), EnkaSettingsScreen::f1));
        combat.add(new Section("Хитбоксы"));
        combat.add(new Toggle("Кастомные хитбоксы", () -> c.hitboxes, v -> c.hitboxes = v));
        combat.add(new Toggle("Только игроки", () -> c.hitboxPlayersOnly, v -> c.hitboxPlayersOnly = v));
        combat.add(new Slider("Толщина линий", 1, 6, 0.5, () -> (double) c.hitboxWidth, v -> c.hitboxWidth = v.floatValue(), EnkaSettingsScreen::f1));
        combat.add(new Choice<>("Цвет", ColorSource.values(), () -> c.hitboxColor, v -> c.hitboxColor = v));

        List<Row> world = new ArrayList<>();
        world.add(new Section("Туман"));
        world.add(new Toggle("Кастомный туман", () -> c.customFog, v -> c.customFog = v));
        world.add(new Slider("Начало", 0, 0.95, 0.05, () -> (double) c.fogStart, v -> c.fogStart = Math.min(v.floatValue(), c.fogEnd - 0.05f), EnkaSettingsScreen::pct));
        world.add(new Slider("Конец", 0.1, 1, 0.05, () -> (double) c.fogEnd, v -> { c.fogEnd = v.floatValue(); c.fogStart = Math.min(c.fogStart, c.fogEnd - 0.05f); }, EnkaSettingsScreen::pct));
        world.add(new Choice<>("Цвет", ColorSource.values(), () -> c.fogColor, v -> c.fogColor = v));
        world.add(new Slider("Сила оттенка", 0, 1, 0.05, () -> (double) c.fogTint, v -> c.fogTint = v.floatValue(), EnkaSettingsScreen::pct));
        world.add(new Section("Небо"));
        world.add(new Toggle("Кастомное небо", () -> c.customSky, v -> c.customSky = v));
        world.add(new Choice<>("Режим", SkyMode.values(), () -> c.skyMode, v -> c.skyMode = v));
        world.add(new Section("Атмосферные частицы"));
        world.add(new Toggle("Включить", () -> c.ambient, v -> c.ambient = v));
        world.add(new Choice<>("Вид", ParticleStyle.values(), () -> c.ambientStyle, v -> c.ambientStyle = v));
        world.add(new Slider("Плотность", 0.1, 1, 0.05, () -> (double) c.ambientDensity, v -> c.ambientDensity = v.floatValue(), EnkaSettingsScreen::pct));
        world.add(new Section("Круги прыжка"));
        world.add(new Toggle("Включить", () -> c.jumpCircles, v -> c.jumpCircles = v));
        world.add(new Choice<>("Текстура", CircleStyle.values(), () -> c.circleStyle, v -> c.circleStyle = v));
        world.add(new Slider("Размер", 0.4, 2.5, 0.1, () -> (double) c.circleSize, v -> c.circleSize = v.floatValue(), EnkaSettingsScreen::f1));
        world.add(new Slider("Длительность", 0.3, 2, 0.1, () -> (double) c.circleDuration, v -> c.circleDuration = v.floatValue(), v -> f1(v) + " с"));

        List<Row> hands = new ArrayList<>();
        hands.add(new Section("Анимации"));
        hands.add(new Toggle("Включить настройку рук", () -> c.handsEnabled, v -> c.handsEnabled = v));
        hands.add(new Choice<>("Взмах / удар", HandAnim.values(), () -> c.handAnim, v -> c.handAnim = v));
        hands.add(new Slider("Скорость взмаха", 0.5, 2, 0.05, () -> (double) c.swingSpeed, v -> c.swingSpeed = v.floatValue(), v -> f2(v) + "x"));
        hands.add(new Toggle("Без анимации смены предмета", () -> c.noEquipAnim, v -> c.noEquipAnim = v));
        hands.add(new Section("Положение"));
        hands.add(new Slider("Размер", 0.4, 1.5, 0.05, () -> (double) c.handScale, v -> c.handScale = v.floatValue(), EnkaSettingsScreen::f2));
        hands.add(new Slider("Ось X", -1, 1, 0.02, () -> (double) c.handX, v -> c.handX = v.floatValue(), EnkaSettingsScreen::f2));
        hands.add(new Slider("Ось Y", -1, 1, 0.02, () -> (double) c.handY, v -> c.handY = v.floatValue(), EnkaSettingsScreen::f2));
        hands.add(new Slider("Ось Z", -1, 1, 0.02, () -> (double) c.handZ, v -> c.handZ = v.floatValue(), EnkaSettingsScreen::f2));
        hands.add(new Button("Сбросить руки", () -> { c.handScale = 1; c.handX = 0; c.handY = 0; c.handZ = 0; c.swingSpeed = 1; c.handAnim = HandAnim.VANILLA; }));

        List<Row> screen = new ArrayList<>();
        screen.add(new Section("Соотношение сторон"));
        screen.add(new Choice<>("Режим", AspectMode.values(), () -> c.aspect, v -> c.aspect = v));
        screen.add(new Slider("Растяг (свой)", 0.6, 2, 0.01, () -> (double) c.stretch, v -> c.stretch = v.floatValue(), v -> f2(v) + "x").when(() -> c.aspect == AspectMode.CUSTOM));

        List<Row> theme = new ArrayList<>();
        theme.add(new Section("Акцент"));
        theme.add(new Choice<>("Режим", AccentMode.values(), () -> c.accentMode, v -> c.accentMode = v));
        theme.add(new ColorRow("Цвет 1", () -> c.customColor1, v -> c.customColor1 = v));
        theme.add(new ColorRow("Цвет 2", () -> c.customColor2, v -> c.customColor2 = v).when(() -> c.accentMode == AccentMode.GRADIENT));
        theme.add(new Slider("Скорость перелива", 0, 4, 0.1, () -> (double) c.gradientSpeed, v -> c.gradientSpeed = v.floatValue(), v -> f1(v) + "x"));
        theme.add(new Section("Стекло и меню"));
        theme.add(new Slider("Непрозрачность стекла", 0.25, 0.95, 0.01, () -> (double) c.glassOpacity, v -> c.glassOpacity = v.floatValue(), EnkaSettingsScreen::pct));
        theme.add(new Toggle("Главное меню Enka", () -> c.customMainMenu, v -> c.customMainMenu = v));
        theme.add(new Toggle("Звуки меню", () -> c.menuSounds, v -> c.menuSounds = v));
        theme.add(new Slider("Громкость меню", 0, 1, 0.05, () -> (double) c.menuVolume, v -> c.menuVolume = v.floatValue(), EnkaSettingsScreen::pct));
        theme.add(new Toggle("24-часовой формат", () -> c.clock24h, v -> c.clock24h = v));

        categories.add(new Category("◎", "HUD", hud));
        categories.add(new Category("✚", "Прицел", cross));
        categories.add(new Category("⚔", "Бой", combat));
        categories.add(new Category("☁", "Мир", world));
        categories.add(new Category("✋", "Руки", hands));
        categories.add(new Category("▣", "Экран", screen));
        categories.add(new Category("✦", "Тема", theme));
        if (selected >= categories.size()) selected = 0;
    }

    private static java.util.function.DoubleFunction<String> Rows_f1() { return EnkaSettingsScreen::f1; }

    @Override
    protected void init() {
        ww = Math.min(560, width - 24);
        wh = Math.min(340, height - 24);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        footer.clear();
        int bw = 86, bh = 18, by = wy + wh - FOOTER + 6;
        footer.add(new GlassButton("", "Готово", this::close).at(wx + ww - bw - 10, by, bw, bh));
        footer.add(new GlassButton("", "Редактор HUD", () -> client.setScreen(new HudEditorScreen(this))).at(wx + ww - bw * 2 - 18, by, bw, bh));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Anim.frame();
        mouseX = mx; mouseY = my;
        open = Anim.to(open, 1f, 9f);
        float a = Anim.easeOutCubic(open);
        float s = 0.94f + 0.06f * Anim.easeOutBack(Math.min(1f, open));

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(width / 2f, height / 2f);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-width / 2f, -height / 2f);

        RenderUtil.glassPanel(ctx, wx, wy, ww, wh, 16, a, false);

        // ---- боковая панель
        int sx = wx + 6, sy = wy + 6, sw = SIDEBAR - 6, sh = wh - 12;
        RenderUtil.roundRect(ctx, sx, sy, sw, sh, 11, Theme.argb(0.35f * a, Theme.GLASS_DARK));
        RenderUtil.gradientTextScaled(ctx, "Enka", sx + 12, sy + 10, 1.6f, a, true);
        RenderUtil.text(ctx, "Visuals", sx + 12, sy + 26, Theme.alpha(Theme.TEXT_DIM, a));

        int itemH = 22, listY = sy + 44;
        float target = selected;
        pill = pill < 0 ? target : Anim.to(pill, target, 16f);
        int py = Math.round(listY + pill * itemH);
        RenderUtil.shadow(ctx, sx + 6, py, sw - 12, itemH - 2, 6, Theme.alpha(Theme.accent(0.1f), 0.35f * a));
        RenderUtil.accentRect(ctx, sx + 6, py, sw - 12, itemH - 2, 9, 0.85f * a);
        RenderUtil.gloss(ctx, sx + 6, py, sw - 12, itemH - 2, 9, a);
        for (int i = 0; i < categories.size(); i++) {
            Category cat = categories.get(i);
            int iy = listY + i * itemH;
            boolean hov = RenderUtil.inside(mx, my, sx + 6, iy, sw - 12, itemH - 2);
            if (hov && i != selected) RenderUtil.roundRect(ctx, sx + 6, iy, sw - 12, itemH - 2, 9, Theme.argb(0.06f * a, 0xFFFFFF));
            int col = i == selected ? 0xFFFFFFFF : (hov ? Theme.TEXT : Theme.TEXT_DIM);
            RenderUtil.text(ctx, cat.icon(), sx + 14, iy + 6, Theme.alpha(col, a));
            RenderUtil.text(ctx, cat.name(), sx + 28, iy + 6, Theme.alpha(col, a));
        }
        RenderUtil.text(ctx, "Right Shift", sx + 12, sy + sh - 14, Theme.alpha(Theme.TEXT_MUTED, a));

        // ---- заголовок
        int cx = wx + SIDEBAR + 8, cw = ww - SIDEBAR - 16;
        Category cat = categories.get(selected);
        RenderUtil.textScaled(ctx, cat.name(), cx + 4, wy + 11, 1.4f, Theme.alpha(Theme.TEXT, a), false);
        RenderUtil.accentRect(ctx, cx + 4, wy + HEADER - 4, 34, 2, 1, a);

        // ---- содержимое
        int top = wy + HEADER + 2, bottom = wy + wh - FOOTER;
        int contentH = 0;
        for (Row r : cat.rows()) if (r.visible.getAsBoolean()) contentH += r.height() + 2;
        float maxScroll = Math.max(0, contentH - (bottom - top) + 6);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        scroll = Anim.to(scroll, scrollTarget, 18f);

        ctx.enableScissor(cx, top, cx + cw, bottom);
        int y = top + 2 - Math.round(scroll);
        for (Row r : cat.rows()) {
            if (!r.visible.getAsBoolean()) continue;
            boolean active = my >= top && my < bottom && open > 0.9f;
            if (y + r.height() > top - 40 && y < bottom + 40) r.render(ctx, cx, y, cw - 6, mx, my, active);
            y += r.height() + 2;
        }
        ctx.disableScissor();

        // полоса прокрутки
        if (maxScroll > 0) {
            int trackH = bottom - top - 8;
            int barH = Math.max(18, Math.round(trackH * (bottom - top) / (float) contentH));
            int barY = top + 4 + Math.round((trackH - barH) * (scroll / maxScroll));
            RenderUtil.roundRect(ctx, wx + ww - 7, barY, 3, barH, 1, Theme.argb(0.35f * a, 0xFFFFFF));
        }

        // ---- подвал
        ctx.fill(cx, bottom, cx + cw, bottom + 1, Theme.argb(0.08f * a, 0xFFFFFF));
        for (GlassButton b : footer) b.render(ctx, mx, my, a);

        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ ввод

    @Override
    public void mouseMoved(double x, double y) { mouseX = x; mouseY = y; super.mouseMoved(x, y); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int button = click.button();
        double mx = mouseX, my = mouseY;
        if (button == 0) for (GlassButton b : footer) if (b.click(mx, my)) return true;

        int sx = wx + 6, sy = wy + 6, sw = SIDEBAR - 6;
        int listY = sy + 44, itemH = 22;
        for (int i = 0; i < categories.size(); i++) {
            if (RenderUtil.inside(mx, my, sx + 6, listY + i * itemH, sw - 12, itemH - 2)) {
                if (selected != i) { selected = i; scroll = scrollTarget = 0; Sounds.click(); }
                return true;
            }
        }

        int cx = wx + SIDEBAR + 8, cw = ww - SIDEBAR - 16;
        int top = wy + HEADER + 2, bottom = wy + wh - FOOTER;
        if (my >= top && my < bottom && mx >= cx && mx < cx + cw) {
            int y = top + 2 - Math.round(scroll);
            for (Row r : categories.get(selected).rows()) {
                if (!r.visible.getAsBoolean()) continue;
                if (my >= y && my < y + r.height()) {
                    if (r.click(mx, my, cx, y, cw - 6, button)) {
                        dragging = r;
                        EnkaConfig.save();
                        return true;
                    }
                    break;
                }
                y += r.height() + 2;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) { dragging.release(); dragging = null; EnkaConfig.save(); }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scrollTarget -= (float) v * 26f;
        return true;
    }

    @Override
    public void close() {
        EnkaConfig.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
