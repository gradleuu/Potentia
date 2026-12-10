package io.max.potentia.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import io.max.monumentum.api.MonumentumApi;
import io.max.monumentum.api.ability.Ability;
import io.max.monumentum.api.ability.AbilityApi;
import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.status.StatusApi;
import io.max.potentia.config.PotentiaConfig;
import io.wispforest.owo.ui.base.BaseComponent;
import io.wispforest.owo.ui.core.OwoUIDrawContext;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Sprite;

public final class AbilityBar extends BaseComponent {
  private static final int[][] OUTLINE = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

  private final Supplier<PotentiaConfig> options;
  private final Map<String, Long> readyAtNanos;
  private List<AbilityInfo> shown = List.of();
  private String className = "";
  private int silenceInitial;

  public AbilityBar(Supplier<PotentiaConfig> options, Map<String, Long> readyAtNanos) {
    this.options = options;
    this.readyAtNanos = readyAtNanos;
  }

  public void refresh(List<AbilityInfo> shown, String className) {
    this.shown = shown;
    this.className = className;
    PotentiaConfig o = options.get();
    int size = Math.max(1, o.iconSize);
    int total = size * shown.size() + o.iconGap * Math.max(0, shown.size() - 1);
    sizing(Sizing.fixed(o.horizontal ? total : size), Sizing.fixed(o.horizontal ? size : total));
  }

  @Override
  public void draw(
      OwoUIDrawContext context, int mouseX, int mouseY, float partialTicks, float delta) {
    MinecraftClient client = MinecraftClient.getInstance();
    if (!AbilityIcons.ready()
        || shown.isEmpty()
        || client.options.hudHidden
        || client.player == null
        || client.player.isSpectator()) {
      return;
    }
    PotentiaConfig o = options.get();
    int size = Math.max(1, o.iconSize);
    int step = size + o.iconGap;
    int pad = Math.max(1, size / 8);
    int silence =
        MonumentumApi.find(StatusApi.class)
            .map(s -> s.status().silenceRemainingTicks())
            .orElse(0);
    AbilityApi abilities = MonumentumApi.find(AbilityApi.class).orElse(null);
    silenceInitial = silence <= 0 ? 0 : Math.max(silenceInitial, silence);
    float silenceFraction = silence <= 0 ? 0 : (float) silence / silenceInitial;
    long now = System.nanoTime();

    for (int pass = 0; pass < 2; pass++) {
      for (int i = 0; i < shown.size(); i++) {
        AbilityInfo info = shown.get(i);
        String owner = info.className().orElse(className);
        int x = x() + (o.horizontal ? i * step : 0);
        int y = y() + (o.horizontal ? 0 : i * step);
        Ability ability = abilities == null ? null : abilities.ability(info.name()).orElse(null);
        int cooldown = ability == null ? 0 : ability.remainingCooldownTicks();
        int charges = ability == null ? info.maxCharges() : ability.charges();
        boolean hasCharges =
            info.maxCharges() > 1 || info.maxCharges() == 1 && info.cooldownTicks() <= 0;

        if (pass == 0) {
          RenderSystem.enableBlend();
          RenderSystem.defaultBlendFunc();
          RenderSystem.setShaderColor(1, 1, 1, 1);

          Long readyAt = readyAtNanos.get(info.name());
          float anim = readyAt == null ? 20 : (now - readyAt) / 50_000_000f;
          float t = Math.max(0, Math.min(1, 1 - Math.abs(anim - 2) / 2));
          float scaled = size * (o.resizeWhenReady ? 1 + 0.08f * t * t * (3 - 2 * t) : 1);
          int ss = Math.round(scaled);
          int sx = Math.round(x - (scaled - size) / 2);
          int sy = Math.round(y - (scaled - size) / 2);

          Optional<String> mode = ability == null ? Optional.empty() : ability.mode();
          boolean full = hasCharges && charges == info.maxCharges();
          context.drawSprite(sx, sy, 0, ss, ss, AbilityIcons.icon(owner, info.name(), mode, full));

          float fraction =
              info.cooldownTicks() <= 0
                  ? 0
                  : Math.min(Math.max((float) cooldown / info.cooldownTicks(), silenceFraction), 1);
          if (fraction > 0) {
            Sprite overlay = AbilityIcons.shared("cooldown_overlay");
            int h =
                Math.round(
                    ss
                        * (float) overlay.getContents().getHeight()
                        / overlay.getContents().getWidth());
            int top = sy + (ss - h) / 2;
            context.enableScissor(sx, top + Math.round(h * (1 - fraction)), sx + ss, top + h);
            context.drawSprite(sx, top, 0, ss, h, overlay);
            context.disableScissor();
          }
          if (o.readyFlashIntensity > 0 && anim < 8) {
            RenderSystem.setShaderColor(1, 1, 1, o.readyFlashIntensity * (1 - anim / 8));
            context.drawSprite(sx, sy, 0, ss, ss, AbilityIcons.shared("off_cooldown"));
            RenderSystem.setShaderColor(1, 1, 1, 1);
          }
          context.drawSprite(sx, sy, 0, ss, ss, AbilityIcons.border(owner, silence > 0));
        } else {
          TextRenderer font = client.textRenderer;
          if ((cooldown > 0 || silence > 0) && o.showCooldownText) {
            int ticks = Math.max(cooldown, silence);
            int tenths = (ticks + 1) / 2;
            String time =
                ticks < o.tenthsBelowSeconds * 20
                    ? tenths / 10 + "." + tenths % 10
                    : String.valueOf((int) Math.ceil(ticks / 20f));
            outlined(
                context,
                font,
                time,
                x + (size - font.getWidth(time)) / 2,
                y + ((size - font.fontHeight) / 2) + 1);
          }
          if (hasCharges) {
            String count = String.valueOf(charges);
            int left = x + pad;
            int top = y + pad;
            outlined(context, font, count, left + 1, top);
          }
        }
      }
    }
  }

  private static void outlined(DrawContext context, TextRenderer font, String text, int x, int y) {
    for (int[] d : OUTLINE) {
      context.drawText(font, text, x + d[0], y + d[1], 0xFF000000, false);
    }
    context.drawText(font, text, x, y, 0xFFEEEEEE, false);
  }
}
