package com.enka.visuals.mixin;

import com.enka.visuals.config.EnkaConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Скорость анимации взмаха — только для своего игрока и только визуально. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void enka$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        EnkaConfig c = EnkaConfig.get();
        if (!c.handsEnabled || Math.abs(c.swingSpeed - 1f) < 0.01f) return;
        if ((Object) this != MinecraftClient.getInstance().player) return;
        cir.setReturnValue(Math.max(1, Math.round(cir.getReturnValue() / c.swingSpeed)));
    }
}
