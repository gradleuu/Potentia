package io.max.potentia.hud;

import static io.max.potentia.Potentia.LOGGER;

import com.mojang.blaze3d.systems.RenderSystem;
import io.max.monumentum.api.ability.Ability;
import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.playerclass.ClassInfo;
import io.max.monumentum.api.status.PlayerStatus;
import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.config.PotentiaConfig.DurationBarSide;
import io.max.potentia.config.PotentiaConfig.DurationMode;
import io.max.potentia.config.PotentiaConfig.TextPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;

public final class AbilityBar {
  static final long TICK_NANOS = 50_000_000L;
  private static final int PLACEHOLDER_ICONS = 3;

  public record Slot(
      AbilityInfo info, @Nullable Ability ability, String owner, String orderId, int packetIndex) {
    public String name() {
      return info.name();
    }

    public boolean isPassive() {
      return info.cooldownTicks() == 0 && info.maxCharges() == 0;
    }

    public boolean hasCharges() {
      return info.maxCharges() > 1 || info.maxCharges() == 1 && info.cooldownTicks() <= 0;
    }

    public int cooldownTicks() {
      return ability == null ? 0 : ability.remainingCooldownTicks();
    }

    public int durationTicks() {
      return ability == null ? 0 : ability.remainingDurationTicks();
    }

    public int charges() {
      return ability == null ? info.maxCharges() : ability.charges();
    }
  }

  public record Bounds(int x, int y, int width, int height) {
    public boolean contains(double px, double py) {
      return px >= x && px < x + width && py >= y && py < y + height;
    }
  }

  private final AbilityTracker tracker;
  private @Nullable String reordering;
  private boolean broken;

  public AbilityBar(AbilityTracker tracker) {
    this.tracker = tracker;
  }

  public List<Slot> slots() {
    ClassInfo playerClass = AbilityTracker.currentClass();
    boolean showAll = showsEverything();
    List<Slot> slots = new ArrayList<>();
    for (AbilityInfo info : AbilityTracker.ordered(playerClass)) {
      Slot slot =
          new Slot(
              info,
              AbilityTracker.ability(info.name()),
              AbilityTracker.owner(info, playerClass),
              AbilityTracker.orderId(info, playerClass),
              playerClass.abilities().indexOf(info));
      if (isVisible(slot, true, showAll)) {
        slots.add(slot);
      }
    }
    return slots;
  }

  private static boolean isVisible(Slot slot, boolean forSpace, boolean showAll) {
    PotentiaConfig o = PotentiaConfig.get();
    if (slot.isPassive()) {
      return o.showPassives;
    }
    if (forSpace && !o.condenseOnlyOnCooldown) {
      return true;
    }
    return !o.showOnlyOnCooldown
        || showAll
        || slot.cooldownTicks() > 0
        || slot.info().maxCharges() > 0
            && (slot.info().cooldownTicks() <= 0 || o.alwaysShowAbilitiesWithCharges);
  }

  boolean showsEverything() {
    return reordering != null || MinecraftClient.getInstance().currentScreen instanceof EditScreen;
  }

  public Bounds bounds(List<Slot> slots) {
    PotentiaConfig o = PotentiaConfig.get();
    int size = iconSize(o);
    int length = length(slots.isEmpty() ? PLACEHOLDER_ICONS : slots.size(), o);
    int width = o.horizontal ? length : size;
    int height = o.horizontal ? size : length;
    MinecraftClient client = MinecraftClient.getInstance();
    HudPosition position = o.position();
    return new Bounds(
        position.left(client.getWindow().getScaledWidth(), width),
        position.top(client.getWindow().getScaledHeight(), height),
        width,
        height);
  }

  public int closestIndex(int count, double relX, double relY) {
    PotentiaConfig o = PotentiaConfig.get();
    int step = iconSize(o) + o.iconGap;
    double along = o.horizontal ? relX : relY;
    int index = (int) Math.floor((along + o.iconGap / 2.0) / step);
    return Math.max(0, Math.min(count - 1, index));
  }

  public @Nullable Slot slotAt(List<Slot> slots, Bounds bounds, double px, double py) {
    if (slots.isEmpty() || !bounds.contains(px, py)) {
      return null;
    }
    PotentiaConfig o = PotentiaConfig.get();
    int size = iconSize(o);
    int index = closestIndex(slots.size(), px - bounds.x(), py - bounds.y());
    int start = index * (size + o.iconGap);
    double along = o.horizontal ? px - bounds.x() : py - bounds.y();
    Slot slot = slots.get(index);
    boolean onIcon = along >= start && along < start + size;
    return onIcon && isVisible(slot, false, showsEverything()) ? slot : null;
  }

  static int iconSize(PotentiaConfig o) {
    return Math.max(1, o.iconSize);
  }

  static int length(int count, PotentiaConfig o) {
    return iconSize(o) * count + o.iconGap * Math.max(0, count - 1);
  }

  void startReorder(String orderId) {
    reordering = orderId;
  }

  @Nullable
  String reordering() {
    return reordering;
  }

  void stopReorder() {
    reordering = null;
  }

  public void render(DrawContext context, float tickDelta) {
    if (broken) {
      return;
    }
    PotentiaConfig o = PotentiaConfig.get();
    MinecraftClient client = MinecraftClient.getInstance();
    if (!o.enabled
        || !AbilityIcons.ready()
        || client.options.hudHidden
        || client.player == null
        || client.player.isSpectator()) {
      return;
    }
    try {
      List<Slot> slots = slots();
      Bounds bounds = bounds(slots);
      if (slots.isEmpty() && client.currentScreen instanceof EditScreen) {
        drawPlaceholder(context, client.textRenderer, bounds);
      }
      if (slots.isEmpty() && !o.debugOverlay) {
        return;
      }
      MatrixStack matrices = context.getMatrices();
      matrices.push();
      matrices.translate(bounds.x(), bounds.y(), o.inFrontOfChat ? 100 : 0);
      try {
        drawSlots(context, client.textRenderer, o, slots);
        if (o.debugOverlay) {
          DebugOverlay.draw(context, client.textRenderer, tracker, o, slots);
        }
      } finally {
        matrices.pop();
        RenderSystem.setShaderColor(1, 1, 1, 1);
      }
    } catch (RuntimeException e) {
      broken = true;
      LOGGER.error("Ability bar broke and is hidden until restart", e);
    }
  }

  private void drawSlots(
      DrawContext context, TextRenderer font, PotentiaConfig o, List<Slot> slots) {
    int size = iconSize(o);
    int step = size + o.iconGap;
    boolean ascending = o.ascendingRenderOrder;
    boolean showAll = showsEverything();
    int textColor = 0xFF000000 | o.textColor.getRGB() & 0xFFFFFF;
    PlayerStatus status = AbilityTracker.status();
    int silence = status.silenceRemainingTicks();
    int initialSilence = status.initialSilenceTicks();
    float silenceFraction =
        silence <= 0 || initialSilence <= 0 ? 0 : (float) silence / initialSilence;
    long now = System.nanoTime();

    for (int layer = 0; layer < 2; layer++) {
      for (int i = 0; i < slots.size(); i++) {
        int index = ascending ? i : slots.size() - 1 - i;
        Slot slot = slots.get(index);
        if (!isVisible(slot, false, showAll)) {
          continue;
        }
        int x = o.horizontal ? index * step : 0;
        int y = o.horizontal ? 0 : index * step;
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (layer == 0) {
          drawIcon(context, o, slot, x, y, size, silence, silenceFraction, now);
        } else {
          drawNumbers(context, font, o, slot, x, y, size, silence, textColor);
        }
      }
    }
  }

  private void drawIcon(
      DrawContext context,
      PotentiaConfig o,
      Slot slot,
      int x,
      int y,
      int size,
      int silence,
      float silenceFraction,
      long now) {
    AbilityTracker.State state = tracker.find(slot.name());
    float anim =
        state == null || state.readyAtNanos == Long.MIN_VALUE
            ? 20
            : (now - state.readyAtNanos) / (float) TICK_NANOS;
    float scale = o.resizeWhenReady ? 1 + 0.08f * smoothStep(1 - Math.abs(anim - 2) / 2) : 1;
    float scaled = size * scale;
    float sx = x - (scaled - size) / 2;
    float sy = y - (scaled - size) / 2;

    float durationFraction = durationFraction(slot);
    if (durationFraction > 0 && o.durationMode == DurationMode.CIRCLE) {
      int colour = durationFraction > 0.1f ? 0xFF00FF00 : 0xFFFF0000;
      float thickness = Math.max(1, 4 * size / 32f);
      float centre = scaled / 2;
      Draw.partialRing(
          context, sx + centre, sy + centre, size / 2f, thickness, durationFraction, colour);
    }

    boolean full = slot.hasCharges() && slot.charges() == slot.info().maxCharges();
    Optional<String> mode = slot.ability() == null ? Optional.empty() : slot.ability().mode();
    Sprite icon = AbilityIcons.icon(slot.owner(), slot.name(), mode, full);
    Draw.sprite(context, icon, sx, sy, scaled, scaled);

    int fullCooldown = slot.info().cooldownTicks();
    if (fullCooldown > 0) {
      float cooldown = (float) slot.cooldownTicks() / fullCooldown;
      float fraction = Math.min(Math.max(cooldown, silenceFraction), 1);
      if (fraction > 0) {
        Sprite overlay = AbilityIcons.shared("cooldown_overlay");
        float height =
            scaled * overlay.getContents().getHeight() / (float) overlay.getContents().getWidth();
        float top = sy + (scaled - height) / 2;
        Draw.partialSprite(context, overlay, sx, top, scaled, height, 0, 1 - fraction, 1, 1);
      }
    }
    if (o.readyFlashIntensity > 0 && anim < 8) {
      RenderSystem.setShaderColor(1, 1, 1, o.readyFlashIntensity * (1 - anim / 8));
      Draw.sprite(context, AbilityIcons.shared("off_cooldown"), sx, sy, scaled, scaled);
      RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    Draw.sprite(context, AbilityIcons.border(slot.owner(), silence > 0), sx, sy, scaled, scaled);

    if (durationFraction > 0 && o.durationMode == DurationMode.BAR) {
      drawDurationBar(context, o, sx, sy, size, durationFraction, slot.owner());
    }
  }

  private static float durationFraction(Slot slot) {
    int initial = slot.ability() == null ? 0 : slot.ability().initialDurationTicks();
    if (initial <= 0) {
      initial = slot.info().durationTicks().orElse(0);
    }
    return initial <= 0 ? 0 : Math.min(1, (float) slot.durationTicks() / initial);
  }

  private static void drawDurationBar(
      DrawContext context,
      PotentiaConfig o,
      float originX,
      float originY,
      int size,
      float fraction,
      String owner) {
    Sprite background = AbilityIcons.durationBar(owner, "background");
    Sprite bar = AbilityIcons.durationBar(owner, "full");
    Sprite overlay = AbilityIcons.durationBar(owner, "overlay");
    if (background == null || bar == null || overlay == null) {
      return;
    }
    float unit = size / 32f;
    float barHeight = 8 * unit;
    boolean horizontal =
        o.durationBarSide == DurationBarSide.FOLLOW
            ? o.horizontal
            : o.durationBarSide == DurationBarSide.HORIZONTAL;
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(originX + size / 2f, originY + size / 2f, 0);
    if (!horizontal) {
      matrices.multiply(RotationAxis.NEGATIVE_Z.rotationDegrees(90));
    }
    matrices.translate(
        unit * o.durationBarOffsetX, unit * o.durationBarOffsetY - barHeight / 2f, 0);
    float backgroundWidth = size;
    float barWidth = widthLike(bar, background, backgroundWidth);
    float overlayWidth = widthLike(overlay, background, backgroundWidth);
    Draw.sprite(context, background, -backgroundWidth / 2, 0, backgroundWidth, barHeight);
    Draw.partialSprite(context, bar, -barWidth / 2, 0, barWidth, barHeight, 0, 0, fraction, 1);
    Draw.sprite(context, overlay, -overlayWidth / 2, 0, overlayWidth, barHeight);
    matrices.pop();
  }

  private static float widthLike(Sprite sprite, Sprite reference, float referenceWidth) {
    return (float) sprite.getContents().getWidth()
        / reference.getContents().getWidth()
        * referenceWidth;
  }

  private static void drawNumbers(
      DrawContext context,
      TextRenderer font,
      PotentiaConfig o,
      Slot slot,
      int x,
      int y,
      int size,
      int silence,
      int colour) {
    int cooldown = slot.cooldownTicks();
    if ((cooldown > 0 || silence > 0) && o.showCooldownText) {
      String time = formatTicks(Math.max(cooldown, silence), o.tenthsBelowSeconds);
      int width = font.getWidth(time);
      if (o.cooldownTextPosition == TextPosition.CENTER) {
        int left = x + (size - width) / 2;
        int top = y + (size - font.fontHeight) / 2 + 1;
        Draw.outlinedText(context, font, time, left, top, colour);
      } else {
        Draw.outlinedText(
            context,
            font,
            time,
            x + size - o.textOffset - width,
            y + size - o.textOffset - font.fontHeight,
            colour);
      }
    }
    if (slot.hasCharges()) {
      String charges = String.valueOf(slot.charges());
      Draw.outlinedText(context, font, charges, x + o.textOffset, y + o.textOffset, colour);
    }
    if (o.showDurationText && slot.durationTicks() > 0) {
      drawDurationText(context, font, o, slot.durationTicks(), x, y, size, colour);
    }
  }

  private static void drawDurationText(
      DrawContext context,
      TextRenderer font,
      PotentiaConfig o,
      int ticks,
      int x,
      int y,
      int size,
      int colour) {
    String text = String.format(Locale.ROOT, "%.1f", ticks / 20f);
    float width = font.getWidth(text) * 0.5f;
    float height = font.fontHeight * 0.5f;
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    if (o.horizontal) {
      matrices.translate(x + (size - width) / 2, y - height - 1, 0);
    } else {
      matrices.translate(x - width - 2, y + (size - height) / 2, 0);
    }
    matrices.scale(0.5f, 0.5f, 1);
    context.drawText(font, text, 0, 0, colour, true);
    matrices.pop();
  }

  static String formatTicks(int ticks, int tenthsBelowSeconds) {
    if (ticks < tenthsBelowSeconds * 20) {
      int tenths = (ticks + 1) / 2;
      return tenths / 10 + "." + tenths % 10;
    }
    return String.valueOf((int) Math.ceil(ticks / 20f));
  }

  private static void drawPlaceholder(DrawContext context, TextRenderer font, Bounds b) {
    context.fill(b.x(), b.y(), b.x() + b.width(), b.y() + b.height(), 0x80000000);
    context.drawBorder(b.x(), b.y(), b.width(), b.height(), 0xFFAAAAAA);
    context.drawCenteredTextWithShadow(
        font,
        Text.translatable("potentia.edit.placeholder"),
        b.x() + b.width() / 2,
        b.y() + (b.height() - font.fontHeight) / 2,
        0xFFFFFFFF);
  }

  private static float smoothStep(float f) {
    if (f <= 0) {
      return 0;
    }
    if (f >= 1) {
      return 1;
    }
    return f * f * (3 - 2 * f);
  }
}
