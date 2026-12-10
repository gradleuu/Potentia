package io.max.potentia;

import io.max.potentia.config.ConfigScreen;
import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.config.UmmImport;
import io.max.potentia.hud.AbilityBar;
import io.max.potentia.hud.AbilityIcons;
import io.max.potentia.hud.AbilityTracker;
import io.max.potentia.hud.BarInteraction;
import io.max.potentia.hud.EditScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Potentia implements ClientModInitializer {
  public static final String MOD_ID = "potentia";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
  private static final String KEY_CATEGORY = "key.categories.potentia";

  private static @Nullable AbilityBar bar;

  public static @Nullable AbilityBar bar() {
    return bar;
  }

  @Override
  public void onInitializeClient() {
    PotentiaConfig.HANDLER.load();
    AbilityIcons.register();

    AbilityTracker tracker = new AbilityTracker();
    tracker.start();
    bar = new AbilityBar(tracker);
    new BarInteraction(bar).register();
    UmmImport.register();

    KeyBinding edit = key("key.potentia.hud_editor");
    KeyBinding debug = key("key.potentia.debug_overlay");
    KeyBinding settings = key("key.potentia.settings");
    ClientTickEvents.END_CLIENT_TICK.register(client -> {
      while (edit.wasPressed()) {
        client.setScreen(new EditScreen(client.currentScreen));
      }
      while (debug.wasPressed()) {
        toggleDebugOverlay(client);
      }
      while (settings.wasPressed()) {
        client.setScreen(ConfigScreen.create(client.currentScreen));
      }
    });
  }

  private static KeyBinding key(String id) {
    return KeyBindingHelper.registerKeyBinding(
        new KeyBinding(id, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, KEY_CATEGORY));
  }

  private static void toggleDebugOverlay(MinecraftClient client) {
    PotentiaConfig config = PotentiaConfig.get();
    config.debugOverlay = !config.debugOverlay;
    PotentiaConfig.save();
    if (client.player != null) {
      String state = config.debugOverlay ? "on" : "off";
      client.player.sendMessage(Text.translatable("potentia.debug_overlay." + state), true);
    }
  }
}
