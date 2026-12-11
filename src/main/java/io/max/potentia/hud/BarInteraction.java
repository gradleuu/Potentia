package io.max.potentia.hud;

import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.hud.AbilityBar.Bounds;
import io.max.potentia.hud.AbilityBar.Slot;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

public final class BarInteraction {
  private final AbilityBar bar;
  private boolean moving;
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
    List<Slot> slots = bar.slots();
    Bounds bounds = bar.bounds(slots);
    if (button == 1) {
      Slot slot = hovered(slots, bounds, x, y);
      if (slot == null) {
        return false;
      }
      List<String> pinned = PotentiaConfig.get().pinned;
      if (!pinned.remove(slot.orderId())) {
        pinned.add(slot.orderId());
      }
      PotentiaConfig.save();
      return true;
    }
    if (!bounds.contains(x, y)) {
      return false;
    }
    if (slots.isEmpty() || Screen.hasControlDown()) {
      if (slots.isEmpty() && !(MinecraftClient.getInstance().currentScreen instanceof EditScreen)) {
        return false;
      }
      moving = true;
      grabX = x - bounds.x();
      grabY = y - bounds.y();
      startLeft = bounds.x();
      startTop = bounds.y();
      return true;
    }
    Slot slot = bar.slotAt(slots, bounds, x, y);
    if (slot == null) {
      return false;
    }
    bar.startReorder(slot.orderId());
    return true;
  }

  private boolean mouseReleased(int button) {
    if (button != 0 || !moving && bar.reordering() == null) {
      return false;
    }
    stop();
    return true;
  }

  private void stop() {
    if (moving || bar.reordering() != null) {
      PotentiaConfig.save();
    }
    moving = false;
    bar.stopReorder();
  }

  private void afterRender(DrawContext context, int mouseX, int mouseY) {
    if (moving) {
      move(mouseX, mouseY);
    } else if (bar.reordering() != null) {
      reorder(mouseX, mouseY);
    } else if (PotentiaConfig.get().tooltips) {
      List<Slot> slots = bar.slots();
      Slot slot = hovered(slots, bar.bounds(slots), mouseX, mouseY);
      if (slot != null) {
        boolean pinned = PotentiaConfig.get().pinned.contains(slot.orderId());
        Text hint = Text.translatable(pinned ? "potentia.pin.remove" : "potentia.pin.add")
            .formatted(Formatting.GRAY);
        context.drawTooltip(
            MinecraftClient.getInstance().textRenderer,
            List.of(Text.literal(slot.name()), hint),
            mouseX,
            mouseY);
      }
    }
  }

  private @Nullable Slot hovered(List<Slot> slots, Bounds bounds, double x, double y) {
    Slot slot = bar.slotAt(slots, bounds, x, y);
    return slot != null ? slot : bar.pinnedSlotAt(bar.pinnedSlots(), x, y);
  }

  private void move(int mouseX, int mouseY) {
    Bounds bounds = bar.bounds(bar.slots());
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
    PotentiaConfig.get()
        .setPosition(
            HudPosition.dragged(
                left,
                top,
                bounds.width(),
                bounds.height(),
                client.getWindow().getScaledWidth(),
                client.getWindow().getScaledHeight(),
                !Screen.hasAltDown()));
  }

  private void reorder(int mouseX, int mouseY) {
    String dragged = bar.reordering();
    List<Slot> slots = bar.slots();
    if (slots.isEmpty()) {
      return;
    }
    Bounds bounds = bar.bounds(slots);
    int index = bar.closestIndex(slots.size(), mouseX - bounds.x(), mouseY - bounds.y());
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
