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
import io.max.potentia.config.PotentiaConfig.DurationTextPosition;
import io.max.potentia.config.PotentiaConfig.TextPosition;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;

public final class AbilityBar {
  static final long TICK_NANOS = 50_000_000L;
  private static final int PLACEHOLDER_ICONS = 3;
  private static final int ROW_GAP = 2;
  private static final int HIDDEN_TOP = 44;
  private static final int HIDDEN_SIZE = 16;

  public enum Group {
    MAIN,
    UTILITY,
    PINNED,
    HIDDEN
  }

  private record Layout(int size, int gap, boolean horizontal, HudPosition position) {}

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
  private float alpha = 1;
  private long lastBusyNanos = System.nanoTime();

  public AbilityBar(AbilityTracker tracker) {
    this.tracker = tracker;
  }

  public static Group group(String orderId) {
    PotentiaConfig o = PotentiaConfig.get();
    if (o.pinned.contains(orderId)) {
      return Group.PINNED;
    }
    if (o.hidden.contains(orderId)) {
      return Group.HIDDEN;
    }
    return o.utility.contains(orderId) ? Group.UTILITY : Group.MAIN;
  }

  public static void setGroup(String orderId, Group group) {
    PotentiaConfig o = PotentiaConfig.get();
    o.pinned.remove(orderId);
    o.hidden.remove(orderId);
    o.utility.remove(orderId);
    switch (group) {
      case PINNED -> o.pinned.add(orderId);
      case HIDDEN -> o.hidden.add(orderId);
      case UTILITY -> o.utility.add(orderId);
      case MAIN -> {}
    }
  }

  public List<Slot> members(Group group) {
    return allSlots().stream().filter(slot -> group(slot.orderId()) == group).toList();
  }

  public List<Slot> slots(Group bar) {
    boolean showAll = showsEverything();
    return members(bar).stream().filter(slot -> isVisible(slot, true, showAll)).toList();
  }

  public Bounds rowBounds(Group row, List<Slot> slots) {
    PotentiaConfig o = PotentiaConfig.get();
    int size = rowSize(row);
    int length = size * slots.size() + ROW_GAP * Math.max(0, slots.size() - 1);
    Window window = MinecraftClient.getInstance().getWindow();
    int top = row == Group.PINNED
        ? window.getScaledHeight() / 2 + o.pinnedOffsetY - size / 2
        : HIDDEN_TOP;
    return new Bounds((window.getScaledWidth() - length) / 2, top, length, size);
  }

  public @Nullable Slot rowSlotAt(Group row, List<Slot> slots, double px, double py) {
    Bounds bounds = rowBounds(row, slots);
    if (slots.isEmpty() || !bounds.contains(px, py)) {
      return null;
    }
    int size = rowSize(row);
    int index = (int) ((px - bounds.x()) / (size + ROW_GAP));
    boolean onIcon = px - bounds.x() - index * (size + ROW_GAP) < size;
    return onIcon && index < slots.size() ? slots.get(index) : null;
  }

  private static int rowSize(Group row) {
    return row == Group.PINNED ? Math.max(1, PotentiaConfig.get().pinnedSize) : HIDDEN_SIZE;
  }

  private static List<Slot> allSlots() {
    ClassInfo playerClass = AbilityTracker.currentClass();
    List<Slot> slots = new ArrayList<>();
    for (AbilityInfo info : AbilityTracker.ordered(playerClass)) {
      slots.add(new Slot(
          info,
          AbilityTracker.ability(info.name()),
          AbilityTracker.owner(info, playerClass),
          AbilityTracker.orderId(info, playerClass),
          playerClass.abilities().indexOf(info)));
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

  private static Layout layout(Group bar) {
    PotentiaConfig o = PotentiaConfig.get();
    return bar == Group.UTILITY
        ? new Layout(
            Math.max(1, o.utilityIconSize), o.iconGap, o.utilityHorizontal, o.utilityPosition)
        : new Layout(iconSize(o), o.iconGap, o.horizontal, o.position());
  }

  public Bounds bounds(Group bar, List<Slot> slots) {
    Layout l = layout(bar);
    int count = slots.isEmpty() ? PLACEHOLDER_ICONS : slots.size();
    int length = l.size() * count + l.gap() * Math.max(0, count - 1);
    int width = l.horizontal() ? length : l.size();
    int height = l.horizontal() ? l.size() : length;
    Window window = MinecraftClient.getInstance().getWindow();
    return new Bounds(
        l.position().left(window.getScaledWidth(), width),
        l.position().top(window.getScaledHeight(), height),
        width,
        height);
  }

  public int closestIndex(Group bar, int count, double relX, double relY) {
    Layout l = layout(bar);
    double along = l.horizontal() ? relX : relY;
    int index = (int) Math.floor((along + l.gap() / 2.0) / (l.size() + l.gap()));
    return Math.max(0, Math.min(count - 1, index));
  }

  public @Nullable Slot slotAt(Group bar, List<Slot> slots, Bounds bounds, double px, double py) {
    if (slots.isEmpty() || !bounds.contains(px, py)) {
      return null;
    }
    Layout l = layout(bar);
    int index = closestIndex(bar, slots.size(), px - bounds.x(), py - bounds.y());
    int start = index * (l.size() + l.gap());
    double along = l.horizontal() ? px - bounds.x() : py - bounds.y();
    Slot slot = slots.get(index);
    boolean onIcon = along >= start && along < start + l.size();
    return onIcon && isVisible(slot, false, showsEverything()) ? slot : null;
  }

  static int iconSize(PotentiaConfig o) {
    return Math.max(1, o.iconSize);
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
      alpha = alpha(o, client);
      boolean editing = client.currentScreen instanceof EditScreen;
      TextRenderer font = client.textRenderer;
      List<Slot> main = slots(Group.MAIN);
      List<Slot> utility = slots(Group.UTILITY);
      Bounds mainBounds = bounds(Group.MAIN, main);
      Bounds utilityBounds = bounds(Group.UTILITY, utility);
      if (editing || reordering != null) {
        if (main.isEmpty()) {
          drawPlaceholder(context, font, mainBounds, "potentia.edit.placeholder");
        }
        if (utility.isEmpty()) {
          drawPlaceholder(context, font, utilityBounds, "potentia.edit.placeholder.utility");
        }
      }
      if (alpha <= 0.01f) {
        return;
      }
      MatrixStack matrices = context.getMatrices();
      matrices.push();
      matrices.translate(0, (1 - alpha) * 8, o.inFrontOfChat ? 100 : 0);
      try {
        drawBar(context, font, o, Group.MAIN, main, mainBounds);
        drawBar(context, font, o, Group.UTILITY, utility, utilityBounds);
        drawRow(context, font, o, Group.PINNED, o.pinnedCooldownTextScale);
        if (editing) {
          drawHidden(context, font, o);
        }
        if (o.durationMode == DurationMode.CROSSHAIR) {
          drawTimers(context, font, o, client.getWindow());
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

  private float alpha(PotentiaConfig o, MinecraftClient client) {
    if (!o.fadeWhenIdle
        || client.currentScreen instanceof ChatScreen
        || client.currentScreen instanceof EditScreen) {
      return 1;
    }
    long now = System.nanoTime();
    boolean busy = AbilityTracker.status().silenceRemainingTicks() > 0
        || allSlots().stream().anyMatch(s -> s.cooldownTicks() > 0 || s.durationTicks() > 0);
    if (busy) {
      lastBusyNanos = now;
    }
    long idleSince = Math.max(lastBusyNanos, tracker.lastActivityNanos());
    float idle = (now - idleSince) / 1e9f - o.fadeAfterSeconds;
    return Math.max(0, Math.min(1, 1 - idle));
  }

  private void drawBar(
      DrawContext context,
      TextRenderer font,
      PotentiaConfig o,
      Group bar,
      List<Slot> slots,
      Bounds bounds) {
    boolean debug = bar == Group.MAIN && o.debugOverlay;
    if (slots.isEmpty() && !debug) {
      return;
    }
    Layout l = layout(bar);
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(bounds.x(), bounds.y(), 0);
    drawSlots(
        context, font, o, slots, l.size(), l.gap(), l.horizontal(), true, o.cooldownTextScale);
    if (debug) {
      DebugOverlay.draw(context, font, tracker, o, slots);
    }
    matrices.pop();
  }

  private void drawRow(
      DrawContext context, TextRenderer font, PotentiaConfig o, Group row, float textScale) {
    List<Slot> slots = members(row);
    if (slots.isEmpty()) {
      return;
    }
    Bounds bounds = rowBounds(row, slots);
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(bounds.x(), bounds.y(), 0);
    drawSlots(context, font, o, slots, bounds.height(), ROW_GAP, true, false, textScale);
    matrices.pop();
  }

  private void drawHidden(DrawContext context, TextRenderer font, PotentiaConfig o) {
    if (members(Group.HIDDEN).isEmpty()) {
      return;
    }
    context.drawCenteredTextWithShadow(
        font,
        Text.translatable("potentia.edit.hidden"),
        context.getScaledWindowWidth() / 2,
        HIDDEN_TOP - font.fontHeight - 2,
        0xFFAAAAAA);
    drawRow(context, font, o, Group.HIDDEN, 0.5f);
  }

  private void drawTimers(DrawContext context, TextRenderer font, PotentiaConfig o, Window window) {
    List<Slot> active = allSlots().stream()
        .filter(slot -> slot.durationTicks() > 0 && group(slot.orderId()) != Group.HIDDEN)
        .toList();
    if (active.isEmpty()) {
      return;
    }
    float width = Math.max(1, o.timerBarWidth);
    float height = Math.max(font.fontHeight + 2, width / 8);
    float left = window.getScaledWidth() / 2f - o.timerOffsetX - width;
    float top = window.getScaledHeight() / 2f - (active.size() * (height + ROW_GAP) - ROW_GAP) / 2f;
    int base = argb(o.textColor);
    RenderSystem.setShaderColor(1, 1, 1, alpha);
    RenderSystem.enableBlend();
    RenderSystem.defaultBlendFunc();
    for (int i = 0; i < active.size(); i++) {
      Slot slot = active.get(i);
      float y = top + i * (height + ROW_GAP);
      float fraction = durationFraction(slot);
      drawBarSprites(context, slot.owner(), left, y, width, height, fraction > 0 ? fraction : 1);
      String time = seconds(slot.durationTicks());
      float textTop = y + (height - font.fontHeight) / 2 + 1;
      float timeLeft = left + width - 3 - font.getWidth(time);
      int colour = timerColour(o, slot.durationTicks(), base);
      drawText(context, font, time, timeLeft, textTop, 1, colour, true);
      String name = font.trimToWidth(slot.name(), Math.max(0, (int) (timeLeft - left) - 6));
      drawText(context, font, name, left + 3, textTop, 1, base, true);
    }
  }

  private void drawSlots(
      DrawContext context,
      TextRenderer font,
      PotentiaConfig o,
      List<Slot> slots,
      int size,
      int gap,
      boolean horizontal,
      boolean applyVisibility,
      float textScale) {
    int step = size + gap;
    boolean ascending = o.ascendingRenderOrder;
    boolean showAll = showsEverything();
    int textColor = argb(o.textColor);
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
        if (applyVisibility && !isVisible(slot, false, showAll)) {
          continue;
        }
        int x = horizontal ? index * step : 0;
        int y = horizontal ? 0 : index * step;
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (layer == 0) {
          drawIcon(context, o, slot, x, y, size, horizontal, silence, silenceFraction, now);
        } else {
          drawNumbers(
              context, font, o, slot, x, y, size, horizontal, textScale, silence, textColor, now);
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
      boolean barHorizontal,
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

    Sprite icon = icon(slot);
    if (o.grayOnCooldown && slot.cooldownTicks() > 0) {
      RenderSystem.setShaderColor(0.5f, 0.5f, 0.5f, alpha);
    }
    Draw.sprite(context, icon, sx, sy, scaled, scaled);
    RenderSystem.setShaderColor(1, 1, 1, alpha);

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
      RenderSystem.setShaderColor(1, 1, 1, alpha * o.readyFlashIntensity * (1 - anim / 8));
      Draw.sprite(context, AbilityIcons.shared("off_cooldown"), sx, sy, scaled, scaled);
      RenderSystem.setShaderColor(1, 1, 1, alpha);
    }

    boolean silenced = silence > 0 || o.silencedBorderOnCooldown && slot.cooldownTicks() > 0;
    Draw.sprite(context, AbilityIcons.border(slot.owner(), silenced), sx, sy, scaled, scaled);

    if (durationFraction > 0 && o.durationMode == DurationMode.BAR) {
      drawDurationBar(context, o, sx, sy, size, barHorizontal, durationFraction, slot.owner());
    }
  }

  private static Sprite icon(Slot slot) {
    boolean full = slot.hasCharges() && slot.charges() == slot.info().maxCharges();
    Optional<String> mode = slot.ability() == null ? Optional.empty() : slot.ability().mode();
    return AbilityIcons.icon(slot.owner(), slot.name(), mode, full);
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
      boolean barHorizontal,
      float fraction,
      String owner) {
    float unit = size / 32f;
    float barHeight = 8 * unit;
    boolean horizontal =
        o.durationBarSide == DurationBarSide.FOLLOW
            ? barHorizontal
            : o.durationBarSide == DurationBarSide.HORIZONTAL;
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(originX + size / 2f, originY + size / 2f, 0);
    if (!horizontal) {
      matrices.multiply(RotationAxis.NEGATIVE_Z.rotationDegrees(90));
    }
    matrices.translate(
        unit * o.durationBarOffsetX, unit * o.durationBarOffsetY - barHeight / 2f, 0);
    drawBarSprites(context, owner, -size / 2f, 0, size, barHeight, fraction);
    matrices.pop();
  }

  private static void drawBarSprites(
      DrawContext context,
      String owner,
      float left,
      float top,
      float width,
      float height,
      float fraction) {
    Sprite background = AbilityIcons.durationBar(owner, "background");
    Sprite bar = AbilityIcons.durationBar(owner, "full");
    Sprite overlay = AbilityIcons.durationBar(owner, "overlay");
    if (background == null || bar == null || overlay == null) {
      return;
    }
    float centre = left + width / 2;
    float barWidth = widthLike(bar, background, width);
    float overlayWidth = widthLike(overlay, background, width);
    Draw.sprite(context, background, left, top, width, height);
    float barLeft = centre - barWidth / 2;
    Draw.partialSprite(context, bar, barLeft, top, barWidth, height, 0, 0, fraction, 1);
    Draw.sprite(context, overlay, centre - overlayWidth / 2, top, overlayWidth, height);
  }

  private static float widthLike(Sprite sprite, Sprite reference, float referenceWidth) {
    return (float) sprite.getContents().getWidth()
        / reference.getContents().getWidth()
        * referenceWidth;
  }

  private void drawNumbers(
      DrawContext context,
      TextRenderer font,
      PotentiaConfig o,
      Slot slot,
      int x,
      int y,
      int size,
      boolean horizontal,
      float textScale,
      int silence,
      int colour,
      long now) {
    int cooldown = slot.cooldownTicks();
    if ((cooldown > 0 || silence > 0) && o.showCooldownText) {
      int ticks = Math.max(cooldown, silence);
      String time = formatTicks(ticks, o.tenthsBelowSeconds);
      int timeColour = timerColour(o, ticks, colour);
      float scale = textScale;
      float width = font.getWidth(time) * scale;
      float height = font.fontHeight * scale;
      if (o.cooldownTextPosition == TextPosition.CENTER) {
        float left = x + (size - width) / 2;
        float top = y + (size - height) / 2 + scale;
        drawText(context, font, time, left, top, scale, timeColour, true);
      } else {
        float left = x + size - o.textOffset - width;
        float top = y + size - o.textOffset - height;
        drawText(context, font, time, left, top, scale, timeColour, true);
      }
    }
    if (slot.hasCharges()) {
      String charges = String.valueOf(slot.charges());
      Draw.outlinedText(context, font, charges, x + o.textOffset, y + o.textOffset, colour);
    }
    if (o.showDurationText && slot.durationTicks() > 0) {
      String text = seconds(slot.durationTicks());
      float scale = o.durationTextScale;
      float width = font.getWidth(text) * scale;
      float height = font.fontHeight * scale;
      DurationTextPosition side = o.durationTextPosition != DurationTextPosition.AUTO
          ? o.durationTextPosition
          : horizontal ? DurationTextPosition.ABOVE : DurationTextPosition.LEFT;
      float left = switch (side) {
        case LEFT -> x - width - 2;
        case RIGHT -> x + size + 2;
        default -> x + (size - width) / 2;
      };
      float top = switch (side) {
        case ABOVE -> y - height - 1;
        case BELOW -> y + size + 1;
        default -> y + (size - height) / 2;
      };
      int durationColour = timerColour(o, slot.durationTicks(), colour);
      drawText(context, font, text, left, top, scale, durationColour, false);
    }
    AbilityTracker.State state = tracker.find(slot.name());
    if (o.reductionPopups && state != null) {
      float t = (now - state.reducedAtNanos) / 1.5e9f;
      if (t >= 0 && t < 1) {
        String text = String.format(Locale.ROOT, "-%.1fs", state.reducedTicks / 20f);
        float left = x + (size - font.getWidth(text)) / 2f;
        float top = y - font.fontHeight - 2 - t * 10;
        int popupColour = argb(o.reductionPopupColor);
        RenderSystem.setShaderColor(1, 1, 1, alpha * (1 - t));
        drawText(context, font, text, left, top, 1, popupColour, true);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
      }
    }
  }

  private static int timerColour(PotentiaConfig o, int ticks, int base) {
    float seconds = ticks / 20f;
    if (!o.colorTimers || seconds >= o.timerFadeStartSeconds) {
      return base;
    }
    int end = argb(o.timerEndColor);
    float span = o.timerFadeStartSeconds - o.timerFadeEndSeconds;
    if (seconds <= o.timerFadeEndSeconds || span <= 0) {
      return end;
    }
    float t = 2 * (o.timerFadeStartSeconds - seconds) / span;
    int mid = argb(o.timerMidColor);
    return t < 1 ? blend(base, mid, t) : blend(mid, end, t - 1);
  }

  private static int blend(int from, int to, float t) {
    int colour = 0xFF000000;
    for (int shift = 0; shift < 24; shift += 8) {
      int a = from >> shift & 0xFF;
      int b = to >> shift & 0xFF;
      colour |= Math.round(a + (b - a) * t) << shift;
    }
    return colour;
  }

  private static int argb(Color colour) {
    return 0xFF000000 | colour.getRGB() & 0xFFFFFF;
  }

  private static String seconds(int ticks) {
    return String.format(Locale.ROOT, "%.1f", ticks / 20f);
  }

  private static void drawText(
      DrawContext context,
      TextRenderer font,
      String text,
      float left,
      float top,
      float scale,
      int colour,
      boolean outlined) {
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(left, top, 0);
    matrices.scale(scale, scale, 1);
    if (outlined) {
      Draw.outlinedText(context, font, text, 0, 0, colour);
    } else {
      context.drawText(font, text, 0, 0, colour, true);
    }
    matrices.pop();
  }

  static String formatTicks(int ticks, int tenthsBelowSeconds) {
    if (ticks < tenthsBelowSeconds * 20) {
      int tenths = (ticks + 1) / 2;
      return tenths / 10 + "." + tenths % 10;
    }
    return String.valueOf((int) Math.ceil(ticks / 20f));
  }

  private static void drawPlaceholder(
      DrawContext context, TextRenderer font, Bounds b, String label) {
    context.fill(b.x(), b.y(), b.x() + b.width(), b.y() + b.height(), 0x80000000);
    context.drawBorder(b.x(), b.y(), b.width(), b.height(), 0xFFAAAAAA);
    context.drawCenteredTextWithShadow(
        font,
        Text.translatable(label),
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
