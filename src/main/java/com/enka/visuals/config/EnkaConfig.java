package com.enka.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Все настройки Enka Visuals. Хранятся в config/enka-visuals.json.
 */
public final class EnkaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("enka-visuals.json");
    private static EnkaConfig instance = new EnkaConfig();

    public static EnkaConfig get() { return instance; }

    // ---------- Тема ----------
    public AccentMode accentMode = AccentMode.ENKA;
    public int customColor1 = 0xFFE5989B;
    public int customColor2 = 0xFF5F0F40;
    public float gradientSpeed = 1.0f;
    public float glassOpacity = 0.62f;
    public boolean customMainMenu = true;
    public boolean menuSounds = true;
    public float menuVolume = 0.8f;
    public boolean clock24h = true;

    // ---------- HUD ----------
    public boolean hudWatermark = true;
    public boolean hudFps = true;
    public boolean hudPing = true;
    public boolean hudCoords = true;
    public boolean hudArmor = true;
    public boolean hudKeystrokes = true;
    public boolean hudPotions = true;
    public boolean hudTarget = true;
    public boolean hideHudInDebug = true;
    /** Позиции виджетов HUD в долях экрана (0..1). */
    public Map<String, float[]> hudPos = new LinkedHashMap<>();

    // ---------- Прицел ----------
    public boolean crosshair = false;
    public CrosshairStyle crosshairStyle = CrosshairStyle.CROSS;
    public float chSize = 5f;
    public float chGap = 2f;
    public float chThickness = 1f;
    public boolean chOutline = true;
    public boolean chDynamic = true;
    public ColorSource chColor = ColorSource.ACCENT;

    // ---------- Бой ----------
    public boolean killSound = true;
    public KillSound killSoundType = KillSound.CHIME;
    public float killVolume = 0.8f;
    public boolean critSound = true;
    public CritSound critSoundType = CritSound.DING;
    public float critVolume = 0.6f;
    public boolean hitEffects = true;
    public ParticleStyle hitStyle = ParticleStyle.STAR;
    public float hitCount = 10f;
    public float hitSize = 1.0f;
    public boolean critParticles = true;
    public boolean targetMarker = true;
    public MarkerStyle markerStyle = MarkerStyle.ARCS;
    public float markerSize = 1.0f;
    public boolean hitboxes = false;
    public boolean hitboxPlayersOnly = true;
    public float hitboxWidth = 2.0f;
    public ColorSource hitboxColor = ColorSource.ACCENT;

    // ---------- Мир ----------
    public boolean customFog = false;
    public float fogStart = 0.55f;
    public float fogEnd = 1.0f;
    public ColorSource fogColor = ColorSource.ACCENT;
    public float fogTint = 0.45f;
    public boolean customSky = false;
    public SkyMode skyMode = SkyMode.ACCENT;
    public boolean ambient = true;
    public ParticleStyle ambientStyle = ParticleStyle.FIREFLY;
    public float ambientDensity = 0.5f;
    public boolean jumpCircles = true;
    public CircleStyle circleStyle = CircleStyle.RING;
    public float circleSize = 1.0f;
    public float circleDuration = 0.9f;

    // ---------- Руки ----------
    public boolean handsEnabled = true;
    public HandAnim handAnim = HandAnim.VANILLA;
    public float swingSpeed = 1.0f;
    public float handScale = 1.0f;
    public float handX = 0f;
    public float handY = 0f;
    public float handZ = 0f;
    public boolean noEquipAnim = false;

    // ---------- Экран ----------
    public AspectMode aspect = AspectMode.OFF;
    public float stretch = 1.33f;

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    EnkaConfig c = GSON.fromJson(r, EnkaConfig.class);
                    if (c != null) instance = c;
                }
            }
        } catch (Exception e) {
            instance = new EnkaConfig();
        }
        instance.sanitize();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) { GSON.toJson(instance, w); }
        } catch (Exception ignored) { }
    }

    /** Gson может оставить null в enum-полях после обновления — чиним. */
    private void sanitize() {
        if (accentMode == null) accentMode = AccentMode.ENKA;
        if (crosshairStyle == null) crosshairStyle = CrosshairStyle.CROSS;
        if (chColor == null) chColor = ColorSource.ACCENT;
        if (killSoundType == null) killSoundType = KillSound.CHIME;
        if (critSoundType == null) critSoundType = CritSound.DING;
        if (hitStyle == null) hitStyle = ParticleStyle.STAR;
        if (markerStyle == null) markerStyle = MarkerStyle.ARCS;
        if (hitboxColor == null) hitboxColor = ColorSource.ACCENT;
        if (fogColor == null) fogColor = ColorSource.ACCENT;
        if (skyMode == null) skyMode = SkyMode.ACCENT;
        if (ambientStyle == null) ambientStyle = ParticleStyle.FIREFLY;
        if (circleStyle == null) circleStyle = CircleStyle.RING;
        if (handAnim == null) handAnim = HandAnim.VANILLA;
        if (aspect == null) aspect = AspectMode.OFF;
        if (hudPos == null) hudPos = new LinkedHashMap<>();
        fogEnd = Math.min(1f, Math.max(0.1f, fogEnd));
        fogStart = Math.min(fogEnd - 0.05f, Math.max(0f, fogStart));
    }

    // ---------- Перечисления ----------
    public interface Named { String label(); }

    public enum AccentMode implements Named {
        ENKA("Enka 1-5"), SOLID("Свой цвет"), GRADIENT("Свой градиент");
        private final String l; AccentMode(String l) { this.l = l; } public String label() { return l; }
    }
    public enum ColorSource implements Named {
        ACCENT("Акцент"), CUSTOM("Свой цвет"), WHITE("Белый");
        private final String l; ColorSource(String l) { this.l = l; } public String label() { return l; }
    }
    public enum CrosshairStyle implements Named {
        CROSS("Крест"), CROSS_DOT("Крест + точка"), DOT("Точка"), CIRCLE("Круг"), T_SHAPE("T-образный");
        private final String l; CrosshairStyle(String l) { this.l = l; } public String label() { return l; }
    }
    public enum KillSound implements Named {
        CHIME("Перезвон", "kill.chime"), BELL("Колокол", "kill.bell"), POP("Хлопок", "kill.pop"), GLASS("Стекло", "kill.glass");
        private final String l; public final String id;
        KillSound(String l, String id) { this.l = l; this.id = id; } public String label() { return l; }
    }
    public enum CritSound implements Named {
        DING("Динь", "crit.ding"), SLASH("Рассечение", "crit.slash"), SPARK("Искра", "crit.spark");
        private final String l; public final String id;
        CritSound(String l, String id) { this.l = l; this.id = id; } public String label() { return l; }
    }
    public enum ParticleStyle implements Named {
        STAR("Звёзды", "star"), SPARKLE("Блёстки", "sparkle"), HEART("Сердца", "heart"), ORB("Сферы", "orb"),
        FIREFLY("Светлячки", "firefly"), SNOW("Снежинки", "snowflake"), SHARD("Осколки", "shard");
        private final String l; public final String tex;
        ParticleStyle(String l, String tex) { this.l = l; this.tex = tex; } public String label() { return l; }
    }
    public enum MarkerStyle implements Named {
        ARCS("Дуги", "arcs"), ARROWS("Стрелки", "arrows"), SPIRAL("Спираль", "spiral"), ORBIT("Орбита", "");
        private final String l; public final String tex;
        MarkerStyle(String l, String tex) { this.l = l; this.tex = tex; } public String label() { return l; }
    }
    public enum CircleStyle implements Named {
        RING("Кольцо", "ring"), GLOW("Свечение", "glow"), DASHED("Пунктир", "dashed"), HALO("Ореол", "halo");
        private final String l; public final String tex;
        CircleStyle(String l, String tex) { this.l = l; this.tex = tex; } public String label() { return l; }
    }
    public enum SkyMode implements Named {
        ACCENT("Акцент (перелив)"), CUSTOM("Свой цвет"), SUNSET("Вечный закат"), NIGHT("Глубокая ночь");
        private final String l; SkyMode(String l) { this.l = l; } public String label() { return l; }
    }
    public enum HandAnim implements Named {
        VANILLA("Ванильная"), SMOOTH("Плавная"), SLIDE("Скольжение"), STAB("Укол"), SPIN("Вращение"),
        WAVE("Волна"), DOWN("Вниз"), SWANK("Swank");
        private final String l; HandAnim(String l) { this.l = l; } public String label() { return l; }
    }
    public enum AspectMode implements Named {
        OFF("Выкл"), R4_3("4:3"), R5_4("5:4"), R16_10("16:10"), CUSTOM("Свой растяг");
        private final String l; AspectMode(String l) { this.l = l; } public String label() { return l; }
    }
}
