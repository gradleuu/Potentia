package io.max.potentia.hud;

public record HudPosition(
    float relativeX, float relativeY, int offsetX, int offsetY, float alignX, float alignY) {

  public HudPosition {
    relativeX = clamp01(relativeX);
    relativeY = clamp01(relativeY);
    alignX = clamp01(alignX);
    alignY = clamp01(alignY);
  }

  public int left(int screenWidth, int width) {
    return Math.round(screenWidth * relativeX + offsetX - alignX * width);
  }

  public int top(int screenHeight, int height) {
    return Math.round(screenHeight * relativeY + offsetY - alignY * height);
  }

  public static HudPosition dragged(
      double left,
      double top,
      int width,
      int height,
      int screenWidth,
      int screenHeight,
      boolean snapToCentre) {
    float anchorX = nearestAnchor(left, width, screenWidth);
    float anchorY = nearestAnchor(top, height, screenHeight);
    int offsetX = (int) Math.round(left - screenWidth * anchorX + anchorX * width);
    int offsetY = (int) Math.round(top - screenHeight * anchorY + anchorY * height);
    if (snapToCentre) {
      if (anchorX == 0.5f && Math.abs(offsetX) < 10) {
        offsetX = 0;
      }
      if (anchorY == 0.5f && Math.abs(offsetY) < 10) {
        offsetY = 0;
      }
    }
    return new HudPosition(anchorX, anchorY, offsetX, offsetY, anchorX, anchorY);
  }

  private static float nearestAnchor(double start, int size, int screenSize) {
    double toStart = start;
    double toMiddle = Math.abs(start + size / 2.0 - screenSize / 2.0);
    double toEnd = screenSize - (start + size);
    if (toStart < toMiddle && toStart < toEnd) {
      return 0f;
    }
    return toMiddle < toEnd ? 0.5f : 1f;
  }

  private static float clamp01(float value) {
    return Math.max(0f, Math.min(1f, value));
  }
}
