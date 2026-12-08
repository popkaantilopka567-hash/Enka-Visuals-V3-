package com.enka.visuals.world;

import com.enka.visuals.combat.CombatFx;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.config.EnkaConfig.ColorSource;
import com.enka.visuals.render.Theme;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Мировые визуалы: частицы удара, атмосферные частицы, круги прыжка, маркер цели, хитбоксы.
 * Собственная лёгкая система частиц: ничего не регистрирует в реестрах игры и работает
 * только на клиенте. Всё рисуется с тестом глубины — сквозь стены ничего не видно.
 */
public final class WorldFx {
    private WorldFx() { }

    private static final Random RND = new Random();
    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static final Map<String, Identifier> TEX = new HashMap<>();
    private static final int MAX_PARTICLES = 600;

    private static boolean lastOnGround = true;
    private static double groundY;
    private static int ambientCount;

    static Identifier tex(String folder, String name) {
        return TEX.computeIfAbsent(folder + "/" + name, k -> Identifier.of("enka", "textures/" + k + ".png"));
    }

    // ================================================================== данные
    static final class Particle {
        double x, y, z, px, py, pz, vx, vy, vz;
        float size, age, life, roll, rollSpeed, gravity = 0.02f, drag = 0.9f;
        int color;
        Identifier tex;
        boolean ambient;
    }

    static final class Circle {
        double x, y, z;
        float age, life, size;
        Identifier tex;
        float phase;
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
        WorldRenderEvents.AFTER_ENTITIES.register(WorldFx::render);
    }

    // ================================================================== события
    public static void onHit(LivingEntity e, boolean crit) {
        EnkaConfig c = EnkaConfig.get();
        if (!c.hitEffects) return;
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.6, cz = e.getZ();
        int n = Math.round(c.hitCount);
        Identifier t = tex("particle", c.hitStyle.tex);
        for (int i = 0; i < n; i++) {
            Particle p = new Particle();
            p.x = p.px = cx + (RND.nextDouble() - 0.5) * e.getWidth() * 0.6;
            p.y = p.py = cy + (RND.nextDouble() - 0.5) * e.getHeight() * 0.4;
            p.z = p.pz = cz + (RND.nextDouble() - 0.5) * e.getWidth() * 0.6;
            double sp = 0.12 + RND.nextDouble() * 0.22;
            double a = RND.nextDouble() * Math.PI * 2, b = (RND.nextDouble() - 0.3) * Math.PI * 0.5;
            p.vx = Math.cos(a) * Math.cos(b) * sp;
            p.vy = Math.sin(b) * sp + 0.06;
            p.vz = Math.sin(a) * Math.cos(b) * sp;
            p.size = (0.10f + RND.nextFloat() * 0.08f) * c.hitSize;
            p.life = 14 + RND.nextInt(12);
            p.roll = RND.nextFloat() * 6.28f;
            p.rollSpeed = (RND.nextFloat() - 0.5f) * 0.4f;
            p.color = Theme.accentText(RND.nextFloat());
            p.tex = t;
            add(p);
        }
        if (crit && c.critParticles) {
            Identifier sp = tex("particle", "sparkle");
            for (int i = 0; i < 6; i++) {
                Particle p = new Particle();
                p.x = p.px = cx; p.y = p.py = cy; p.z = p.pz = cz;
                double a = i / 6.0 * Math.PI * 2;
                p.vx = Math.cos(a) * 0.28; p.vz = Math.sin(a) * 0.28; p.vy = 0.05;
                p.size = 0.28f * c.hitSize;
                p.life = 10; p.gravity = 0f; p.drag = 0.8f;
                p.color = 0xFFFFFFFF;
                p.tex = sp;
                add(p);
            }
        }
    }

    public static void onKill(LivingEntity e) {
        EnkaConfig c = EnkaConfig.get();
        if (!c.hitEffects) return;
        Identifier orb = tex("particle", "orb"), star = tex("particle", c.hitStyle.tex);
        for (int i = 0; i < 22; i++) {
            Particle p = new Particle();
            p.x = p.px = e.getX() + (RND.nextDouble() - 0.5) * e.getWidth();
            p.y = p.py = e.getY() + RND.nextDouble() * e.getHeight();
            p.z = p.pz = e.getZ() + (RND.nextDouble() - 0.5) * e.getWidth();
            p.vx = (RND.nextDouble() - 0.5) * 0.05;
            p.vy = 0.04 + RND.nextDouble() * 0.08;
            p.vz = (RND.nextDouble() - 0.5) * 0.05;
            p.gravity = -0.002f; p.drag = 0.96f;
            p.size = (0.12f + RND.nextFloat() * 0.12f) * c.hitSize;
            p.life = 30 + RND.nextInt(20);
            p.color = Theme.accentText(i / 22f);
            p.tex = i % 3 == 0 ? star : orb;
            add(p);
        }
    }

    private static void add(Particle p) {
        if (PARTICLES.size() >= MAX_PARTICLES) PARTICLES.remove(0);
        PARTICLES.add(p);
    }

    // ================================================================== тик (20/с)
    private static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity pl = mc.player;
        if (pl == null || mc.world == null) {
            PARTICLES.clear(); CIRCLES.clear(); ambientCount = 0;
            return;
        }
        if (mc.isPaused()) return;
        EnkaConfig c = EnkaConfig.get();

        // частицы
        ambientCount = 0;
        for (Iterator<Particle> it = PARTICLES.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.px = p.x; p.py = p.y; p.pz = p.z;
            p.x += p.vx; p.y += p.vy; p.z += p.vz;
            p.vx *= p.drag; p.vy = p.vy * p.drag - p.gravity; p.vz *= p.drag;
            p.roll += p.rollSpeed;
            p.age++;
            boolean far = p.ambient && pl.squaredDistanceTo(p.x, p.y, p.z) > 26 * 26;
            if (p.age >= p.life || far || (p.ambient && !c.ambient)) it.remove();
            else if (p.ambient) ambientCount++;
        }

        // атмосферные частицы
        if (c.ambient) {
            int want = Math.round(c.ambientDensity * 70);
            Identifier t = tex("particle", c.ambientStyle.tex);
            for (int i = 0; i < 3 && ambientCount < want; i++) {
                double x = pl.getX() + (RND.nextDouble() - 0.5) * 32;
                double y = pl.getY() + (RND.nextDouble() - 0.3) * 12;
                double z = pl.getZ() + (RND.nextDouble() - 0.5) * 32;
                if (!mc.world.isAir(BlockPos.ofFloored(x, y, z))) continue;
                Particle p = new Particle();
                p.x = p.px = x; p.y = p.py = y; p.z = p.pz = z;
                boolean snow = c.ambientStyle == EnkaConfig.ParticleStyle.SNOW;
                p.vx = (RND.nextDouble() - 0.5) * 0.02;
                p.vy = snow ? -0.02 - RND.nextDouble() * 0.02 : (RND.nextDouble() - 0.3) * 0.015;
                p.vz = (RND.nextDouble() - 0.5) * 0.02;
                p.gravity = 0f; p.drag = 1f;
                p.size = 0.06f + RND.nextFloat() * 0.07f;
                p.life = 90 + RND.nextInt(90);
                p.roll = RND.nextFloat() * 6.28f;
                p.rollSpeed = (RND.nextFloat() - 0.5f) * 0.05f;
                p.color = Theme.accentText(RND.nextFloat());
                p.tex = t;
                p.ambient = true;
                add(p);
                ambientCount++;
            }
        }

        // круги прыжка
        boolean onGround = pl.isOnGround();
        if (c.jumpCircles && lastOnGround && !onGround && pl.getVelocity().y > 0.1 && mc.options.jumpKey.isPressed()) {
            Circle ci = new Circle();
            ci.x = pl.getX(); ci.y = groundY + 0.02; ci.z = pl.getZ();
            ci.life = c.circleDuration * 20f;
            ci.size = c.circleSize;
            ci.tex = tex("circle", c.circleStyle.tex);
            ci.phase = RND.nextFloat();
            CIRCLES.add(ci);
            if (CIRCLES.size() > 12) CIRCLES.remove(0);
        }
        if (onGround) groundY = pl.getY();
        lastOnGround = onGround;
        CIRCLES.removeIf(ci -> ++ci.age >= ci.life);
    }

    // ================================================================== отрисовка
    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        EnkaConfig c = EnkaConfig.get();
        VertexConsumerProvider vcp = ctx.consumers();
        MatrixStack ms = ctx.matrices();
        if (vcp == null || ms == null) return;
        Vec3d cam = ctx.worldState().cameraRenderState.pos;
        Quaternionf rot = ctx.worldState().cameraRenderState.orientation;
        float td = mc.getRenderTickCounter().getTickProgress(true);

        ms.push();
        MatrixStack.Entry e = ms.peek();

        // круги прыжка
        for (Circle ci : CIRCLES) {
            float k = Math.min(1f, (ci.age + td) / ci.life);
            float grow = 1f - (float) Math.pow(1f - k, 3);
            float s = ci.size * (0.35f + 0.85f * grow);
            float a = 1f - k * k;
            float spin = (ci.phase + k * 0.35f) * 6.283f;
            VertexConsumer vc = vcp.getBuffer(layer(ci.tex));
            flatQuad(vc, e, (float) (ci.x - cam.x), (float) (ci.y - cam.y), (float) (ci.z - cam.z), s, spin, a);
        }

        // маркер цели
        LivingEntity t = CombatFx.currentTarget();
        if (c.targetMarker && t != null && t.isAlive() && t != mc.player) marker(vcp, e, t, cam, rot, td, c);

        // частицы — группируем по текстуре, чтобы не переключать буферы
        Map<Identifier, List<Particle>> groups = new HashMap<>();
        for (Particle p : PARTICLES) groups.computeIfAbsent(p.tex, k -> new ArrayList<>()).add(p);
        for (Map.Entry<Identifier, List<Particle>> g : groups.entrySet()) {
            VertexConsumer vc = vcp.getBuffer(layer(g.getKey()));
            for (Particle p : g.getValue()) {
                float k = (p.age + td) / p.life;
                float a = p.ambient ? Math.min(1f, Math.min(k * 5f, (1f - k) * 4f)) : 1f - k * k;
                if (a <= 0.01f) continue;
                if (p.ambient) a *= 0.8f + 0.2f * (float) Math.sin((p.age + td) * 0.25f + p.roll);
                double x = p.px + (p.x - p.px) * td, y = p.py + (p.y - p.py) * td, z = p.pz + (p.z - p.pz) * td;
                float size = p.ambient ? p.size : p.size * (1f - k * 0.5f);
                billboard(vc, e, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), size, p.roll + p.rollSpeed * td, rot,
                        p.color, p.color, a);
            }
        }

        // хитбоксы
        if (c.hitboxes) hitboxes(vcp, e, cam, td, c);

        ms.pop();
    }

    private static RenderLayer layer(Identifier tex) {
        return RenderLayers.entityTranslucentEmissive(tex);
    }

    private static void marker(VertexConsumerProvider vcp, MatrixStack.Entry e, LivingEntity t, Vec3d cam, Quaternionf rot, float td, EnkaConfig c) {
        Vec3d pos = t.getLerpedPos(td);
        float time = (float) (Theme.time());
        float hurt = t.hurtTime > 0 ? t.hurtTime / 10f : 0f;
        float base = Math.max(t.getWidth(), t.getHeight() * 0.55f) * 0.85f * c.markerSize * (1f + hurt * 0.15f);
        float cx = (float) (pos.x - cam.x), cy = (float) (pos.y + t.getHeight() * 0.5 - cam.y), cz = (float) (pos.z - cam.z);
        if (c.markerStyle == EnkaConfig.MarkerStyle.ORBIT) {
            VertexConsumer vc = vcp.getBuffer(layer(tex("particle", "orb")));
            float r = t.getWidth() * 0.9f * c.markerSize + 0.2f;
            for (int i = 0; i < 3; i++) {
                for (int trail = 0; trail < 5; trail++) {
                    float ang = time * 3f + i * 2.094f - trail * 0.12f;
                    float oy = (float) Math.sin(time * 2f + i * 2.1f) * t.getHeight() * 0.4f;
                    float s = 0.13f * c.markerSize * (1f - trail * 0.16f);
                    int col = Theme.accentText(i / 3f + trail * 0.03f);
                    billboard(vc, e, cx + (float) Math.cos(ang) * r, cy + oy, cz + (float) Math.sin(ang) * r, s, 0, rot, col, col, 1f - trail * 0.18f);
                }
            }
            return;
        }
        VertexConsumer vc = vcp.getBuffer(layer(tex("marker", c.markerStyle.tex)));
        int c1 = Theme.accentText(0f), c2 = Theme.accentText(0.5f);
        billboard(vc, e, cx, cy, cz, base, time * 1.6f, rot, c1, c2, 0.9f);
    }

    private static void hitboxes(VertexConsumerProvider vcp, MatrixStack.Entry e, Vec3d cam, float td, EnkaConfig c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        VertexConsumer vc = vcp.getBuffer(RenderLayers.lines());
        for (Entity ent : mc.world.getEntities()) {
            if (ent == mc.player || !(ent instanceof LivingEntity) || ent.isInvisible()) continue;
            if (c.hitboxPlayersOnly && !(ent instanceof PlayerEntity)) continue;
            if (ent.squaredDistanceTo(mc.player) > 48 * 48) continue;
            Vec3d lp = ent.getLerpedPos(td);
            Box b = ent.getBoundingBox().offset(lp.x - ent.getX() - cam.x, lp.y - ent.getY() - cam.y, lp.z - ent.getZ() - cam.z);
            int col = switch (c.hitboxColor) {
                case ACCENT -> Theme.accentText((ent.getId() % 7) / 7f);
                case CUSTOM -> c.customColor1 | 0xFF000000;
                default -> 0xFFFFFFFF;
            };
            if (ent instanceof LivingEntity le && le.hurtTime > 0) col = Theme.lerp(col, 0xFFFF4040, le.hurtTime / 10f);
            box(vc, e, b, col, c.hitboxWidth);
        }
    }

    // ================================================================== примитивы
    private static void vertex(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v, int color) {
        vc.vertex(e, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(e, 0f, 1f, 0f);
    }

    /** Квадрат, всегда повёрнутый к камере. c1 — верх, c2 — низ (градиент). */
    private static void billboard(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float s, float roll,
                                  Quaternionf rot, int c1, int c2, float alpha) {
        Vector3f[] v = {new Vector3f(-s, -s, 0), new Vector3f(-s, s, 0), new Vector3f(s, s, 0), new Vector3f(s, -s, 0)};
        for (Vector3f p : v) p.rotateZ(roll).rotate(rot).add(x, y, z);
        int top = Theme.alpha(c1, alpha), bot = Theme.alpha(c2, alpha);
        quad(vc, e, v, new int[]{bot, top, top, bot});
    }

    /** Горизонтальный квадрат на земле с градиентом по углам. */
    private static void flatQuad(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float s, float spin, float alpha) {
        Vector3f[] v = {new Vector3f(-s, 0, -s), new Vector3f(-s, 0, s), new Vector3f(s, 0, s), new Vector3f(s, 0, -s)};
        for (Vector3f p : v) p.rotateY(spin).add(x, y, z);
        int[] cols = new int[4];
        for (int i = 0; i < 4; i++) cols[i] = Theme.alpha(Theme.accentText(i / 4f), alpha);
        quad(vc, e, v, cols);
    }

    /** Двусторонний квадрат. */
    private static void quad(VertexConsumer vc, MatrixStack.Entry e, Vector3f[] v, int[] col) {
        float[][] uv = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
        for (int i = 0; i < 4; i++) vertex(vc, e, v[i].x, v[i].y, v[i].z, uv[i][0], uv[i][1], col[i]);
        for (int i = 3; i >= 0; i--) vertex(vc, e, v[i].x, v[i].y, v[i].z, uv[i][0], uv[i][1], col[i]);
    }

    private static void line(VertexConsumer vc, MatrixStack.Entry e, float x1, float y1, float z1, float x2, float y2, float z2, int col, float w) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5f) return;
        dx /= len; dy /= len; dz /= len;
        vc.vertex(e, x1, y1, z1).color(col).normal(e, dx, dy, dz).lineWidth(w);
        vc.vertex(e, x2, y2, z2).color(col).normal(e, dx, dy, dz).lineWidth(w);
    }

    private static void box(VertexConsumer vc, MatrixStack.Entry e, Box b, int col, float w) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        line(vc, e, x1, y1, z1, x2, y1, z1, col, w); line(vc, e, x1, y1, z2, x2, y1, z2, col, w);
        line(vc, e, x1, y2, z1, x2, y2, z1, col, w); line(vc, e, x1, y2, z2, x2, y2, z2, col, w);
        line(vc, e, x1, y1, z1, x1, y1, z2, col, w); line(vc, e, x2, y1, z1, x2, y1, z2, col, w);
        line(vc, e, x1, y2, z1, x1, y2, z2, col, w); line(vc, e, x2, y2, z1, x2, y2, z2, col, w);
        line(vc, e, x1, y1, z1, x1, y2, z1, col, w); line(vc, e, x2, y1, z1, x2, y2, z1, col, w);
        line(vc, e, x1, y1, z2, x1, y2, z2, col, w); line(vc, e, x2, y1, z2, x2, y2, z2, col, w);
    }

    /** Цвет тумана/неба для «своего цвета» или акцента. */
    public static int colorFor(ColorSource src, float pos) {
        return switch (src) {
            case ACCENT -> Theme.accent(pos);
            case CUSTOM -> EnkaConfig.get().customColor1 | 0xFF000000;
            default -> 0xFFFFFFFF;
        };
    }
}
