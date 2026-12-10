package io.max.potentia.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

final class Draw {
  private static final int[][] OUTLINE = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

  private Draw() {}

  static void sprite(DrawContext context, Sprite sprite, float x, float y, float w, float h) {
    partialSprite(context, sprite, x, y, w, h, 0, 0, 1, 1);
  }

  static void partialSprite(
      DrawContext context,
      Sprite sprite,
      float x,
      float y,
      float w,
      float h,
      float cutX0,
      float cutY0,
      float cutX1,
      float cutY1) {
    if (cutX0 >= cutX1 || cutY0 >= cutY1 || w == 0 || h == 0) {
      return;
    }
    float u0 = sprite.getMinU();
    float v0 = sprite.getMinV();
    float du = sprite.getMaxU() - u0;
    float dv = sprite.getMaxV() - v0;
    RenderSystem.setShaderTexture(0, sprite.getAtlasId());
    RenderSystem.setShader(GameRenderer::getPositionTexProgram);
    Matrix4f m = context.getMatrices().peek().getPositionMatrix();
    float x0 = x + w * cutX0;
    float y0 = y + h * cutY0;
    float x1 = x + w * cutX1;
    float y1 = y + h * cutY1;
    BufferBuilder buffer = Tessellator.getInstance().getBuffer();
    buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
    buffer.vertex(m, x0, y1, 0).texture(u0 + cutX0 * du, v0 + cutY1 * dv).next();
    buffer.vertex(m, x1, y1, 0).texture(u0 + cutX1 * du, v0 + cutY1 * dv).next();
    buffer.vertex(m, x1, y0, 0).texture(u0 + cutX1 * du, v0 + cutY0 * dv).next();
    buffer.vertex(m, x0, y0, 0).texture(u0 + cutX0 * du, v0 + cutY0 * dv).next();
    BufferRenderer.drawWithGlobalProgram(buffer.end());
  }

  static void outlinedText(
      DrawContext context, TextRenderer font, String text, int x, int y, int argb) {
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(0, 0, 1);
    for (int[] d : OUTLINE) {
      context.drawText(font, text, x + d[0], y + d[1], 0xFF000000, false);
    }
    matrices.translate(0, 0, 0.03f);
    context.drawText(font, text, x, y, argb, false);
    matrices.pop();
  }

  static void partialRing(
      DrawContext context,
      float cx,
      float cy,
      float radius,
      float thickness,
      float fraction,
      int argb) {
    int segments = Math.max(1, Math.round(90 * fraction));
    float a = (argb >>> 24 & 0xFF) / 255f;
    float r = (argb >>> 16 & 0xFF) / 255f;
    float g = (argb >>> 8 & 0xFF) / 255f;
    float b = (argb & 0xFF) / 255f;
    float inner = radius - thickness;
    Matrix4f m = context.getMatrices().peek().getPositionMatrix();
    RenderSystem.setShader(GameRenderer::getPositionColorProgram);
    BufferBuilder buffer = Tessellator.getInstance().getBuffer();
    buffer.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
    for (int i = 0; i <= segments; i++) {
      double angle = Math.PI * 2 * fraction * i / segments;
      float sin = (float) -Math.sin(angle);
      float cos = (float) -Math.cos(angle);
      buffer.vertex(m, cx + sin * inner, cy + cos * inner, 0).color(r, g, b, a).next();
      buffer.vertex(m, cx + sin * radius, cy + cos * radius, 0).color(r, g, b, a).next();
    }
    BufferRenderer.drawWithGlobalProgram(buffer.end());
  }
}
