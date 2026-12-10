package io.max.potentia.hud;

import static io.max.potentia.Potentia.LOGGER;

import io.max.monumentum.api.MonumentumApi;
import io.max.monumentum.api.ability.AbilityChange.Kind;
import io.max.monumentum.api.ability.event.AbilityChangeCallback;
import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.playerclass.ClassApi;
import io.max.monumentum.api.playerclass.ClassInfo;
import io.max.monumentum.api.playerclass.event.ClassChangeCallback;
import io.max.potentia.Potentia;
import io.max.potentia.config.ConfigStore;
import io.max.potentia.config.PotentiaConfig;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.hud.Hud;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/** Puts the {@link AbilityBar} on the HUD, keeps it current, and places it where configured. */
public final class AbilityHud implements HudEditorScreen.Target {
  private static final Identifier ID = new Identifier(Potentia.MOD_ID, "ability_bar");

  private final ConfigStore<PotentiaConfig> config;
  private final Map<String, Long> readyAtNanos = new ConcurrentHashMap<>();
  private volatile boolean dirty = true;
  private boolean broken;
  private boolean shown;
  private int lastLayout;
  private AbilityBar bar;
  private int appliedLeft = Integer.MIN_VALUE;
  private int appliedTop = Integer.MIN_VALUE;

  public AbilityHud(ConfigStore<PotentiaConfig> config) {
    this.config = config;
  }

  public void start() {
    // Registering on the API's events is safe before any provider exists — they live in the API.
    ClassChangeCallback.EVENT.register((previous, current) -> dirty = true);
    AbilityChangeCallback.EVENT.register(
        change -> {
          if (change.has(Kind.COOLDOWN_ENDED)) {
            readyAtNanos.put(change.name(), System.nanoTime());
          }
        });
    ClientTickEvents.END_CLIENT_TICK.register(this::tick);
  }

  private void tick(MinecraftClient client) {
    if (broken) {
      return;
    }
    try {
      PotentiaConfig o = config.get();
      ClassInfo playerClass = currentClass();
      List<AbilityInfo> abilities = shown(o, playerClass);
      int layout = Objects.hash(o.enabled, abilities.size(), o.iconSize, o.iconGap, o.horizontal);
      if (layout != lastLayout) {
        lastLayout = layout;
        dirty = true;
      }
      if (dirty) {
        dirty = false;
        showHideAndRefresh(o, playerClass, abilities);
      }
      if (shown) {
        placeOnScreen(client, o);
      }
    } catch (RuntimeException e) {
      broken = true;
      LOGGER.error("Ability bar broke and is hidden until restart", e);
      try {
        hide();
      } catch (RuntimeException ignored) {
      }
    }
  }

  private void showHideAndRefresh(
      PotentiaConfig o, ClassInfo playerClass, List<AbilityInfo> abilities) {
    if (!o.enabled || abilities.isEmpty()) {
      hide();
      return;
    }
    if (bar == null) {
      bar = new AbilityBar(config::get, readyAtNanos);
    }
    bar.refresh(abilities, playerClass.name());
    if (!shown) {
      Hud.add(ID, () -> bar);
      shown = true;
      appliedLeft = Integer.MIN_VALUE;
    }
  }

  private void placeOnScreen(MinecraftClient client, PotentiaConfig o) {
    HudPosition position = new HudPosition(o.anchorX, o.anchorY, o.offsetX, o.offsetY);
    int left = position.leftEdge(client.getWindow().getScaledWidth(), bar.width());
    int top = position.topEdge(client.getWindow().getScaledHeight(), bar.height());
    if (left != appliedLeft || top != appliedTop) {
      bar.positioning(Positioning.absolute(left, top));
      appliedLeft = left;
      appliedTop = top;
    }
  }

  private void hide() {
    if (shown) {
      Hud.remove(ID);
      shown = false;
    }
  }

  // No provider (Monumentum missing, or not initialized yet) means nothing to show, not an error.
  private static ClassInfo currentClass() {
    return MonumentumApi.find(ClassApi.class).map(ClassApi::current).orElse(ClassInfo.NONE);
  }

  private static List<AbilityInfo> shown(PotentiaConfig o, ClassInfo playerClass) {
    return playerClass.abilities().stream()
        .filter(a -> o.showPassives || a.cooldownTicks() > 0 || a.maxCharges() > 0)
        .toList();
  }

  @Override
  public String label() {
    return "ability bar";
  }

  @Override
  public boolean isTurnedOn() {
    return config.get().enabled;
  }

  @Override
  public void setTurnedOn(boolean turnedOn) {
    config.edit(o -> o.enabled = turnedOn);
  }

  @Override
  public HudPosition position() {
    PotentiaConfig o = config.get();
    return new HudPosition(o.anchorX, o.anchorY, o.offsetX, o.offsetY);
  }

  @Override
  public void setPosition(HudPosition position) {
    config.edit(
        o -> {
          o.anchorX = position.anchorX();
          o.anchorY = position.anchorY();
          o.offsetX = position.offsetX();
          o.offsetY = position.offsetY();
        });
  }
}
