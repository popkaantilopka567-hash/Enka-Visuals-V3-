package com.enka.visuals.mixin;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.world.Atmosphere;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Кастомное небо в верхнем мире. */
@Mixin(SkyRendering.class)
public abstract class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void enka$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        EnkaConfig c = EnkaConfig.get();
        if (!c.customSky || !World.OVERWORLD.equals(world.getRegistryKey())) return;
        int alpha = state.skyColor & 0xFF000000;
        state.skyColor = alpha | Atmosphere.sky(state.skyColor & 0xFFFFFF);
        switch (c.skyMode) {
            case SUNSET -> state.sunriseAndSunsetColor = 0xD0FF7A3D;
            case NIGHT -> state.starBrightness = Math.max(state.starBrightness, 0.9f);
            default -> { }
        }
    }
}
