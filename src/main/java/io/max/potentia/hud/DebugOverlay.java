package io.max.potentia.hud;

import io.max.monumentum.api.MonumentumApi;
import io.max.monumentum.api.ability.Ability;
import io.max.monumentum.api.ability.AbilityApi;
import io.max.monumentum.api.ability.AbilityChange.Kind;
import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.playerclass.ClassApi;
import io.max.monumentum.api.playerclass.ClassInfo;
import io.max.monumentum.api.status.StatusApi;
import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.hud.AbilityBar.Slot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

final class DebugOverlay {
  private static final float SCALE = 0.5f;
  private static final int HEADER = 0xFFFFFF55;
  private static final int LINE = 0xFFFFFFFF;
  private static final int MUTED = 0xFFAAAAAA;

  private DebugOverlay() {}

  static void draw(
      DrawContext context,
      TextRenderer font,
      AbilityTracker tracker,
      PotentiaConfig o,
      List<Slot> slots) {
    long now = System.nanoTime();
    int size = AbilityBar.iconSize(o);
    int step = size + o.iconGap;
    int lineHeight = font.fontHeight + 1;
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(0, 0, 200);

    int tallest = 0;
    for (int i = 0; i < slots.size(); i++) {
      List<String> lines = lines(slots.get(i), tracker, now);
      tallest = Math.max(tallest, lines.size());
      float x = o.horizontal ? i * step : size + 3;
      float y = o.horizontal ? -2 - lines.size() * lineHeight * SCALE : i * step;
      drawLines(context, font, lines, x, y, lineHeight, LINE);
    }

    List<String> header = List.of(header(tracker, slots.size(), now));
    float headerY = (o.horizontal ? -2 - tallest * lineHeight * SCALE : 0) - 2 - lineHeight * SCALE;
    drawLines(context, font, header, 0, headerY, lineHeight, HEADER);
    matrices.pop();
  }

  private static void drawLines(
      DrawContext context,
      TextRenderer font,
      List<String> lines,
      float x,
      float y,
      int lineHeight,
      int colour) {
    MatrixStack matrices = context.getMatrices();
    matrices.push();
    matrices.translate(x, y, 0);
    matrices.scale(SCALE, SCALE, 1);
    for (int i = 0; i < lines.size(); i++) {
      int c = i == 0 ? colour : MUTED;
      context.drawText(font, lines.get(i), 0, i * lineHeight, c, true);
    }
    matrices.pop();
  }

  private static List<String> lines(Slot slot, AbilityTracker tracker, long now) {
    AbilityInfo info = slot.info();
    Ability ability = slot.ability();
    AbilityTracker.State state = tracker.find(slot.name());
    List<String> lines = new ArrayList<>();
    lines.add(slot.name());
    lines.add(slot.owner() + " · api#" + slot.apiIndex());
    lines.add("cd " + slot.cooldownTicks() + "/" + info.cooldownTicks() + "t");
    lines.add("ch " + slot.charges() + "/" + info.maxCharges());
    int initial = state == null ? 0 : state.initialDurationTicks;
    String full =
        info.durationTicks().isPresent() ? String.valueOf(info.durationTicks().getAsInt()) : "-";
    lines.add("dur " + slot.durationTicks() + "/" + initial + " (" + full + ")");
    lines.add("mode " + (ability == null ? "-" : ability.mode().orElse("-")));
    if (ability == null) {
      lines.add("no live state");
    } else if (state != null && state.lastChangeNanos != Long.MIN_VALUE) {
      lines.add(kinds(state) + " " + age(now - state.lastChangeNanos) + " #" + state.changes);
    }
    return lines;
  }

  private static String kinds(AbilityTracker.State state) {
    return state.lastKinds.stream()
        .map(Kind::name)
        .map(k -> k.toLowerCase(Locale.ROOT))
        .sorted()
        .collect(Collectors.joining(","));
  }

  private static String header(AbilityTracker tracker, int shown, long now) {
    ClassInfo playerClass = AbilityTracker.currentClass();
    String providers =
        flag("class", MonumentumApi.find(ClassApi.class).isPresent())
            + flag(" ability", MonumentumApi.find(AbilityApi.class).isPresent())
            + flag(" status", MonumentumApi.find(StatusApi.class).isPresent());
    String classAge =
        tracker.classChangedNanos() == Long.MIN_VALUE
            ? "never"
            : age(now - tracker.classChangedNanos()) + " ago";
    return playerClass.name()
        + " · "
        + shown
        + "/"
        + playerClass.abilities().size()
        + " shown · silence "
        + AbilityTracker.silenceTicks()
        + "/"
        + tracker.initialSilenceTicks()
        + "t · class "
        + classAge
        + " · "
        + providers;
  }

  private static String flag(String name, boolean present) {
    return name + (present ? "+" : "-");
  }

  private static String age(long nanos) {
    long ms = nanos / 1_000_000;
    return ms < 1000 ? ms + "ms" : String.format(Locale.ROOT, "%.1fs", ms / 1000.0);
  }
}
