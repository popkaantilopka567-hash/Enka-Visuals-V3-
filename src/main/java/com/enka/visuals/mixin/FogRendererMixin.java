package com.enka.visuals.mixin;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.render.Theme;
import com.enka.visuals.world.Atmosphere;
import com.enka.visuals.world.WorldFx;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

/**
 * Кастомный туман: только цвет и дистанция атмосферного тумана.
 * Туман можно сделать ближе, но не дальше ванильного, а туман воды/лавы/слепоты не трогается.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    private static final String APPLY = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

    @Unique
    private static boolean enka$active(float renderDistanceEnd) {
        return renderDistanceEnd < 1.0e6f && Atmosphere.fogAllowed();
    }

    @Inject(method = APPLY, at = @At("HEAD"))
    private void enka$color(ByteBuffer buffer, int bufPos, Vector4f fogColor, float envStart, float envEnd,
                            float rdStart, float rdEnd, float skyEnd, float cloudEnd, CallbackInfo ci) {
        if (enka$reentry) return;
        EnkaConfig c = EnkaConfig.get();
        if (!enka$active(rdEnd)) return;
        int target;
        float k;
        if (c.customFog && c.fogColor != EnkaConfig.ColorSource.WHITE) {
            target = WorldFx.colorFor(c.fogColor, 0.15f);
            k = c.fogTint;
        } else if (c.customSky) {
            int vanilla = ((int) (fogColor.x * 255) << 16) | ((int) (fogColor.y * 255) << 8) | (int) (fogColor.z * 255);
            target = Atmosphere.sky(vanilla) | 0xFF000000;
            k = 0.5f;
        } else return;
        float bright = Math.max(fogColor.x, Math.max(fogColor.y, fogColor.z));
        float tr = Theme.r(target) * (0.3f + 0.7f * bright), tg = Theme.g(target) * (0.3f + 0.7f * bright), tb = Theme.b(target) * (0.3f + 0.7f * bright);
        fogColor.set(fogColor.x + (tr - fogColor.x) * k, fogColor.y + (tg - fogColor.y) * k, fogColor.z + (tb - fogColor.z) * k, fogColor.w);
    }

    @Shadow
    private void applyFog(ByteBuffer buffer, int bufPos, Vector4f fogColor, float environmentalStart, float environmentalEnd,
                          float renderDistanceStart, float renderDistanceEnd, float skyEnd, float cloudEnd) {
        throw new AssertionError();
    }

    @Unique
    private static boolean enka$reentry;

    /** Дистанция: перевызываем метод с изменёнными значениями (только ближе ванильных). */
    @Inject(method = APPLY, at = @At("HEAD"), cancellable = true)
    private void enka$distance(ByteBuffer buffer, int bufPos, Vector4f fogColor, float envStart, float envEnd,
                               float rdStart, float rdEnd, float skyEnd, float cloudEnd, CallbackInfo ci) {
        if (enka$reentry) return;
        EnkaConfig c = EnkaConfig.get();
        if (!c.customFog || !enka$active(rdEnd)) return;
        float end = Math.min(rdEnd, rdEnd * c.fogEnd);
        float start = Math.min(Math.min(rdStart, rdEnd * c.fogStart), end * 0.95f);
        enka$reentry = true;
        try {
            applyFog(buffer, bufPos, fogColor, envStart, envEnd, start, end, Math.min(skyEnd, end), cloudEnd * c.fogEnd);
        } finally {
            enka$reentry = false;
        }
        ci.cancel();
    }
}
