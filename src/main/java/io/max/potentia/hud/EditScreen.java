package io.max.potentia.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

public final class EditScreen extends Screen {
  private final @Nullable Screen parent;

  public EditScreen(@Nullable Screen parent) {
    super(Text.translatable("potentia.edit.title"));
    this.parent = parent;
  }

  @Override
  public void render(DrawContext context, int mouseX, int mouseY, float delta) {
    super.render(context, mouseX, mouseY, delta);
    context.drawCenteredTextWithShadow(
        textRenderer, Text.translatable("potentia.edit.hint"), width / 2, 8, 0xFFFFFFFF);
    context.drawCenteredTextWithShadow(
        textRenderer, Text.translatable("potentia.edit.hint2"), width / 2, 20, 0xFFAAAAAA);
  }

  @Override
  public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

  @Override
  public boolean shouldPause() {
    return false;
  }

  @Override
  public void close() {
    if (client != null) {
      client.setScreen(parent);
    }
  }
}
