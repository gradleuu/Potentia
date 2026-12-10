package io.max.potentia.config;

import dev.isxander.yacl3.api.YetAnotherConfigLib;
import net.minecraft.client.gui.screen.Screen;
import org.jetbrains.annotations.Nullable;

public final class ConfigScreen {
  private ConfigScreen() {}

  public static Screen create(@Nullable Screen parent) {
    YetAnotherConfigLib generated = PotentiaConfig.HANDLER.generateGui();
    return YetAnotherConfigLib.createBuilder()
        .title(generated.title())
        .categories(generated.categories())
        .save(() -> {
          PotentiaConfig.get().applyPreset();
          PotentiaConfig.save();
        })
        .build()
        .generateScreen(parent);
  }
}
