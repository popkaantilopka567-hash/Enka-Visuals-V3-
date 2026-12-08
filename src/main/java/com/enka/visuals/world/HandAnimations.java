package com.enka.visuals.world;

import com.enka.visuals.config.EnkaConfig.HandAnim;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Набор анимаций взмаха/удара. Заменяют ванильный applySwingOffset. */
public final class HandAnimations {
    private HandAnimations() { }

    public static void apply(MatrixStack m, Arm arm, float p, HandAnim anim) {
        int i = arm == Arm.RIGHT ? 1 : -1;
        float f = MathHelper.sin(p * p * (float) Math.PI);
        float g = MathHelper.sin(MathHelper.sqrt(p) * (float) Math.PI);
        switch (anim) {
            case SMOOTH -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * (45f + f * -10f)));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * g * -10f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -50f));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case SLIDE -> {
                m.translate(0f, 0f, -g * 0.12f);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 45f));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * g * -30f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -40f));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case STAB -> m.translate(0f, g * 0.05f, -g * 0.45f);
            case SPIN -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 45f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-p * 360f));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case WAVE -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * (45f + f * -20f)));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * g * -60f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -30f));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case DOWN -> {
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 45f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -20f));
                m.translate(0f, -g * 0.3f, 0f);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            case SWANK -> {
                m.translate(i * 0.1f * g, 0f, 0f);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * (45f + f * -30f)));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * g * 30f));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -50f));
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * -45f));
            }
            default -> { }
        }
    }
}
