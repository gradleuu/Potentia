package io.max.potentia;

import io.max.potentia.config.ConfigStore;
import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.hud.AbilityHud;
import io.max.potentia.hud.AbilityIcons;
import io.max.potentia.hud.HudEditorScreen;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Potentia implements ClientModInitializer {
  public static final String MOD_ID = "potentia";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  @Override
  public void onInitializeClient() {
    ConfigStore<PotentiaConfig> config =
        ConfigStore.createAndLoad(
            FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"),
            PotentiaConfig.class,
            PotentiaConfig::new);

    AbilityIcons.register();
    AbilityHud hud = new AbilityHud(config);
    hud.start();

    KeyBinding openEditor =
        KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "key.potentia.hud_editor",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                "key.categories.potentia"));
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          while (openEditor.wasPressed()) {
            client.setScreen(new HudEditorScreen(List.of(hud), client.currentScreen));
          }
        });
  }
}
