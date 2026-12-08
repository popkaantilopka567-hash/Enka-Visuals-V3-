package com.enka.visuals.mixin;

import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.gui.EnkaTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Подменяет ванильное главное меню на меню Enka. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen enka$replaceTitle(Screen screen) {
        if (screen instanceof TitleScreen && EnkaConfig.get().customMainMenu) return new EnkaTitleScreen();
        return screen;
    }
}
