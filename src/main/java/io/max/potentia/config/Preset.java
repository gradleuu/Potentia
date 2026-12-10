package io.max.potentia.config;

import io.max.potentia.hud.HudPosition;

public enum Preset {
  CUSTOM(false, 0, 0, 0, 0, 0),
  ABOVE_HOTBAR(true, 0.5f, 0.5f, 1f, 0, -73),
  RIGHT_OF_HOTBAR(true, 0, 0.5f, 1f, 107, 5),
  LEFT_SIDE_OF_SCREEN(false, 0.5f, 0, 0.5f, 0, 0),
  RIGHT_SIDE_OF_SCREEN(false, 0.5f, 1f, 0.5f, 0, 0);

  private final boolean horizontal;
  private final HudPosition position;

  Preset(
      boolean horizontal, float align, float relativeX, float relativeY, int offsetX, int offsetY) {
    this.horizontal = horizontal;
    float alignX = horizontal ? align : relativeX > 0.5f ? 1 : 0;
    float alignY = horizontal ? relativeY > 0.5f ? 1 : 0 : align;
    this.position = new HudPosition(relativeX, relativeY, offsetX, offsetY, alignX, alignY);
  }

  public void applyTo(PotentiaConfig config) {
    if (this == CUSTOM) {
      return;
    }
    config.horizontal = horizontal;
    config.setPosition(position);
  }
}
