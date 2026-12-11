package io.max.potentia.hud;

import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.hud.AbilityBar.Bounds;
import io.max.potentia.hud.AbilityBar.Group;
import io.max.potentia.hud.AbilityBar.Slot;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

public final class BarInteraction {
  private static final Group[] BARS = {Group.MAIN, Group.UTILITY};
  private static final int MENU_ROW = 12;

  private record Menu(String orderId, int x, int y, int width) {}

  private final AbilityBar bar;
  private @Nullable Group moving;
  private @Nullable Menu menu;
  private double grabX;
  private double grabY;
  private int startLeft;
  private int startTop;

  public BarInteraction(AbilityBar bar) {
    this.bar = bar;
  }

  public void register() {
    ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
      if (!(screen instanceof ChatScreen) && !(screen instanceof EditScreen)) {
        return;
      }
      ScreenMouseEvents.allowMouseClick(screen)
          .register((s, x, y, button) -> !mouseClicked(x, y, button));
      ScreenMouseEvents.allowMouseRelease(screen)
          .register((s, x, y, button) -> !mouseReleased(button));
      ScreenEvents.afterRender(screen)
          .register((s, context, mouseX, mouseY, delta) -> afterRender(context, mouseX, mouseY));
      ScreenEvents.remove(screen).register(s -> stop());
    });
  }

  private boolean mouseClicked(double x, double y, int button) {
    if (button > 1 || !PotentiaConfig.get().enabled) {
      return false;
    }
    if (menu != null) {
      Group chosen = menuRow(x, y);
      if (chosen != null && button == 0) {
        AbilityBar.setGroup(menu.orderId(), chosen);
        PotentiaConfig.save();
      }
      menu = null;
      if (chosen != null || button == 0) {
        return true;
      }
    }
    if (button == 1) {
      Slot slot = hovered(x, y);
      if (slot == null) {
        return false;
      }
      openMenu(slot, (int) x, (int) y);
      return true;
    }
    for (Group group : BARS) {
      List<Slot> slots = bar.slots(group);
      Bounds bounds = bar.bounds(group, slots);
      if (!bounds.contains(x, y)) {
        continue;
      }
      boolean showsPlaceholder =
          MinecraftClient.getInstance().currentScreen instanceof EditScreen;
      if (slots.isEmpty() ? showsPlaceholder : Screen.hasControlDown()) {
        moving = group;
        grabX = x - bounds.x();
        grabY = y - bounds.y();
        startLeft = bounds.x();
        startTop = bounds.y();
        return true;
      }
      Slot slot = bar.slotAt(group, slots, bounds, x, y);
      if (slot != null) {
        bar.startReorder(slot.orderId());
        return true;
      }
    }
    return false;
  }

  private boolean mouseReleased(int button) {
    if (button != 0 || moving == null && bar.reordering() == null) {
      return false;
    }
    stop();
    return true;
  }

  private void stop() {
    if (moving != null || bar.reordering() != null) {
      PotentiaConfig.save();
    }
    moving = null;
    menu = null;
    bar.stopReorder();
  }

  private @Nullable Slot hovered(double x, double y) {
    for (Group group : BARS) {
      List<Slot> slots = bar.slots(group);
      Slot slot = bar.slotAt(group, slots, bar.bounds(group, slots), x, y);
      if (slot != null) {
        return slot;
      }
    }
    Slot pinned = bar.rowSlotAt(Group.PINNED, bar.members(Group.PINNED), x, y);
    if (pinned != null || !(MinecraftClient.getInstance().currentScreen instanceof EditScreen)) {
      return pinned;
    }
    return bar.rowSlotAt(Group.HIDDEN, bar.members(Group.HIDDEN), x, y);
  }

  private void openMenu(Slot slot, int x, int y) {
    TextRenderer font = MinecraftClient.getInstance().textRenderer;
    int width = 0;
    for (Group group : Group.values()) {
      width = Math.max(width, font.getWidth(label(group)));
    }
    width += 16;
    int height = Group.values().length * MENU_ROW;
    MinecraftClient client = MinecraftClient.getInstance();
    int left = Math.min(x, client.getWindow().getScaledWidth() - width);
    int top = Math.min(y, client.getWindow().getScaledHeight() - height);
    menu = new Menu(slot.orderId(), left, top, width);
  }

  private @Nullable Group menuRow(double x, double y) {
    if (menu == null || x < menu.x() || x >= menu.x() + menu.width() || y < menu.y()) {
      return null;
    }
    int row = (int) ((y - menu.y()) / MENU_ROW);
    return row < Group.values().length ? Group.values()[row] : null;
  }

  private static Text label(Group group) {
    return Text.translatable("potentia.group." + group.name().toLowerCase(Locale.ROOT));
  }

  private void afterRender(DrawContext context, int mouseX, int mouseY) {
    if (moving != null) {
      move(mouseX, mouseY);
    } else if (bar.reordering() != null) {
      reorder(mouseX, mouseY);
    } else if (menu != null) {
      drawMenu(context, mouseX, mouseY);
    } else if (PotentiaConfig.get().tooltips) {
      Slot slot = hovered(mouseX, mouseY);
      if (slot != null) {
        Text hint = Text.translatable("potentia.slot.hint").formatted(Formatting.GRAY);
        context.drawTooltip(
            MinecraftClient.getInstance().textRenderer,
            List.of(Text.literal(slot.name()), hint),
            mouseX,
            mouseY);
      }
    }
  }

  private void drawMenu(DrawContext context, int mouseX, int mouseY) {
    TextRenderer font = MinecraftClient.getInstance().textRenderer;
    Group current = AbilityBar.group(menu.orderId());
    Group hovered = menuRow(mouseX, mouseY);
    int height = Group.values().length * MENU_ROW;
    context.getMatrices().push();
    context.getMatrices().translate(0, 0, 400);
    context.fill(menu.x(), menu.y(), menu.x() + menu.width(), menu.y() + height, 0xE0101010);
    context.drawBorder(menu.x(), menu.y(), menu.width(), height, 0xFF505050);
    for (Group group : Group.values()) {
      int top = menu.y() + group.ordinal() * MENU_ROW;
      if (group == hovered) {
        context.fill(menu.x() + 1, top + 1, menu.x() + menu.width() - 1, top + MENU_ROW - 1,
            0x40FFFFFF);
      }
      int colour = group == current ? 0xFFFFFF55 : 0xFFFFFFFF;
      String marker = group == current ? "▶" : "";
      context.drawText(font, marker, menu.x() + 3, top + 2, colour, false);
      context.drawText(font, label(group), menu.x() + 12, top + 2, colour, false);
    }
    context.getMatrices().pop();
  }

  private void move(int mouseX, int mouseY) {
    Bounds bounds = bar.bounds(moving, bar.slots(moving));
    double left = mouseX - grabX;
    double top = mouseY - grabY;
    if (Screen.hasShiftDown()) {
      if (Math.abs(left - startLeft) > Math.abs(top - startTop)) {
        top = startTop;
      } else {
        left = startLeft;
      }
    }
    MinecraftClient client = MinecraftClient.getInstance();
    HudPosition position = HudPosition.dragged(
        left,
        top,
        bounds.width(),
        bounds.height(),
        client.getWindow().getScaledWidth(),
        client.getWindow().getScaledHeight(),
        !Screen.hasAltDown());
    if (moving == Group.UTILITY) {
      PotentiaConfig.get().utilityPosition = position;
    } else {
      PotentiaConfig.get().setPosition(position);
    }
  }

  private void reorder(int mouseX, int mouseY) {
    String dragged = bar.reordering();
    Group group = AbilityBar.group(dragged);
    if (!bar.bounds(group, bar.slots(group)).contains(mouseX, mouseY)) {
      for (Group target : BARS) {
        if (target != group && bar.bounds(target, bar.slots(target)).contains(mouseX, mouseY)) {
          AbilityBar.setGroup(dragged, target);
          group = target;
          break;
        }
      }
    }
    List<Slot> slots = bar.slots(group);
    if (slots.isEmpty()) {
      return;
    }
    Bounds bounds = bar.bounds(group, slots);
    int index = bar.closestIndex(group, slots.size(), mouseX - bounds.x(), mouseY - bounds.y());
    String target = slots.get(index).orderId();
    if (target.equals(dragged)) {
      return;
    }
    List<String> order = PotentiaConfig.get().order;
    for (Slot slot : slots) {
      if (!order.contains(slot.orderId())) {
        order.add(slot.orderId());
      }
    }
    int targetIndex = order.indexOf(target);
    order.remove(dragged);
    order.add(targetIndex, dragged);
  }
}
