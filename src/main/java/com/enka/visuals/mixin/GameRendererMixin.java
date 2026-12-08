package com.enka.visuals.mixin;

import com.enka.visuals.world.Atmosphere;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aspect Ratio: растягивает картинку мира по горизонтали (как «растянутое разрешение»). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void enka$aspect(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        float f = Atmosphere.aspectFactor();
        if (Math.abs(f - 1f) < 0.001f) return;
        cir.setReturnValue(new Matrix4f(cir.getReturnValue()).scaleLocal(f, 1f, 1f));
    }
}
