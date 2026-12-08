package com.enka.visuals;

import com.enka.visuals.combat.CombatFx;
import com.enka.visuals.config.EnkaConfig;
import com.enka.visuals.gui.EnkaSettingsScreen;
import com.enka.visuals.gui.HudEditorScreen;
import com.enka.visuals.hud.Crosshair;
import com.enka.visuals.hud.HudManager;
import com.enka.visuals.world.WorldFx;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Enka Visuals — легитные PVP-визуалы. Только клиент:
 * мод не отправляет пакетов, не меняет атаку, движение или видимость сквозь стены.
 */
public class EnkaVisuals implements ClientModInitializer {
    public static final String MOD_ID = "enka";

    private static KeyBinding menuKey;
    private static KeyBinding hudKey;

    @Override
    public void onInitializeClient() {
        EnkaConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.enka.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.enka.hud_editor", GLFW.GLFW_KEY_UNKNOWN, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new EnkaSettingsScreen(null));
            }
            while (hudKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new HudEditorScreen(null));
            }
        });

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), HudManager::render);
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (ctx, tick) -> {
            if (Crosshair.shouldReplace()) Crosshair.render(ctx);
            else vanilla.render(ctx, tick);
        });

        CombatFx.init();
        WorldFx.init();
    }
}
