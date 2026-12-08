package com.enka.visuals.mixin;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.world.HandAnimations;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Положение, размер и анимации рук от первого лица. Только визуал. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void enka$pre(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swingProgress,
                          ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                          CallbackInfo ci) {
        matrices.push();
        EnkaConfig c = EnkaConfig.get();
        if (!c.handsEnabled) return;
        boolean right = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
        float side = right ? 1f : -1f;
        matrices.translate(c.handX * side, c.handY, c.handZ);
        if (c.handScale != 1f) {
            // масштаб вокруг точки, где ванилла держит предмет
            matrices.translate(0.56f * side, -0.52f, -0.72f);
            matrices.scale(c.handScale, c.handScale, c.handScale);
            matrices.translate(-0.56f * side, 0.52f, 0.72f);
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void enka$post(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swingProgress,
                           ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                           CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true)
    private void enka$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        EnkaConfig c = EnkaConfig.get();
        if (!c.handsEnabled || c.handAnim == EnkaConfig.HandAnim.VANILLA) return;
        HandAnimations.apply(matrices, arm, swingProgress, c.handAnim);
        ci.cancel();
    }

    @ModifyVariable(method = "applyEquipOffset", at = @At("HEAD"), argsOnly = true)
    private float enka$equip(float equipProgress) {
        EnkaConfig c = EnkaConfig.get();
        return c.handsEnabled && c.noEquipAnim ? 0f : equipProgress;
    }
}
