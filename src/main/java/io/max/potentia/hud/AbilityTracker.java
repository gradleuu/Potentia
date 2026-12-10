package io.max.potentia.hud;

import io.max.monumentum.api.MonumentumApi;
import io.max.monumentum.api.ability.Ability;
import io.max.monumentum.api.ability.AbilityApi;
import io.max.monumentum.api.ability.AbilityChange;
import io.max.monumentum.api.ability.AbilityChange.Kind;
import io.max.monumentum.api.ability.event.AbilityChangeCallback;
import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.playerclass.ClassApi;
import io.max.monumentum.api.playerclass.ClassInfo;
import io.max.monumentum.api.playerclass.event.ClassChangeCallback;
import io.max.monumentum.api.status.StatusApi;
import io.max.potentia.config.PotentiaConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

public final class AbilityTracker {
  private static final long TICK_NANOS = 50_000_000L;
  private static final String PACK = "unofficial-monumenta-mod";
  private static final Identifier READY_SOUND = new Identifier(PACK, "cooldown_ping");
  private static final Identifier READY_SOUND_ALT = new Identifier(PACK, "cooldown_ping_alt");

  public static final class State {
    long readyAtNanos = Long.MIN_VALUE;
    int initialDurationTicks;
    Set<Kind> lastKinds = Set.of();
    long lastChangeNanos = Long.MIN_VALUE;
    int changes;
    private final Countdown cooldown = new Countdown();
    private final Countdown duration = new Countdown();
  }

  private static final class Countdown {
    private int seenTicks = -1;
    private long seenAtNanos;

    float smooth(int ticks, long now) {
      if (ticks != seenTicks) {
        seenTicks = ticks;
        seenAtNanos = now;
      }
      if (ticks <= 0) {
        return 0;
      }
      float sinceDrop = Math.min(1f, (now - seenAtNanos) / (float) TICK_NANOS);
      return Math.max(ticks - 1, ticks - sinceDrop);
    }
  }

  private final Map<String, State> states = new HashMap<>();
  private final Random random = Random.create();
  private int initialSilenceTicks;
  private long classChangedNanos = Long.MIN_VALUE;

  public void start() {
    AbilityChangeCallback.EVENT.register(this::onAbilityChange);
    ClassChangeCallback.EVENT.register((previous, current) -> onClassChange(current));
    ClientTickEvents.END_CLIENT_TICK.register(client -> trackSilence());
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> client.execute(this::reset));
  }

  private void reset() {
    states.clear();
    initialSilenceTicks = 0;
  }

  private State state(String name) {
    return states.computeIfAbsent(name, n -> new State());
  }

  public @Nullable State find(String name) {
    return states.get(name);
  }

  private void onClassChange(ClassInfo current) {
    classChangedNanos = System.nanoTime();
    initialSilenceTicks = 0;
    rememberOrder(current);
  }

  private static void rememberOrder(ClassInfo playerClass) {
    PotentiaConfig config = PotentiaConfig.get();
    boolean added = false;
    for (AbilityInfo info : playerClass.abilities()) {
      String id = orderId(info, playerClass);
      if (!config.order.contains(id)) {
        config.order.add(id);
        added = true;
      }
    }
    if (added) {
      PotentiaConfig.save();
    }
  }

  private void onAbilityChange(AbilityChange change) {
    long now = System.nanoTime();
    if (change.has(Kind.REMOVED)) {
      states.remove(change.name());
      return;
    }
    State state = state(change.name());
    state.lastKinds = change.kinds();
    state.lastChangeNanos = now;
    state.changes++;
    if (change.has(Kind.ACTIVATED)) {
      int remaining = change.current().map(Ability::remainingDurationTicks).orElse(0);
      int full =
          currentClass().ability(change.name()).map(i -> i.durationTicks().orElse(0)).orElse(0);
      state.initialDurationTicks = Math.max(remaining, full);
    }
    if (change.has(Kind.COOLDOWN_ENDED)) {
      state.readyAtNanos = now;
      playReadySound(change.name());
    }
  }

  private void playReadySound(String name) {
    PotentiaConfig config = PotentiaConfig.get();
    if (!config.enabled || config.readySoundVolume <= 0) {
      return;
    }
    List<AbilityInfo> ordered = ordered(currentClass());
    int index = 0;
    for (int i = 0; i < ordered.size(); i++) {
      if (ordered.get(i).name().equals(name)) {
        index = i;
      }
    }
    float min = config.readySoundPitchMin;
    float max = config.readySoundPitchMax;
    float pitch = index == 0 ? min : min + (max - min) * index / (ordered.size() - 1);
    MinecraftClient.getInstance()
        .getSoundManager()
        .play(
            new PositionedSoundInstance(
                config.readySoundAlternative ? READY_SOUND_ALT : READY_SOUND,
                SoundCategory.MASTER,
                config.readySoundVolume,
                pitch,
                random,
                false,
                0,
                SoundInstance.AttenuationType.NONE,
                0,
                0,
                0,
                true));
  }

  private void trackSilence() {
    int silence = silenceTicks();
    initialSilenceTicks = silence <= 0 ? 0 : Math.max(initialSilenceTicks, silence);
  }

  public static ClassInfo currentClass() {
    return MonumentumApi.find(ClassApi.class).map(ClassApi::current).orElse(ClassInfo.NONE);
  }

  public static @Nullable Ability ability(String name) {
    return MonumentumApi.find(AbilityApi.class).flatMap(api -> api.ability(name)).orElse(null);
  }

  public static int silenceTicks() {
    return MonumentumApi.find(StatusApi.class)
        .map(s -> s.status().silenceRemainingTicks())
        .orElse(0);
  }

  public int initialSilenceTicks() {
    return initialSilenceTicks;
  }

  public long classChangedNanos() {
    return classChangedNanos;
  }

  public static List<AbilityInfo> ordered(ClassInfo playerClass) {
    List<String> order = PotentiaConfig.get().order;
    List<AbilityInfo> sorted = new ArrayList<>(playerClass.abilities());
    sorted.sort(
        Comparator.comparingInt(info -> {
          int i = order.indexOf(orderId(info, playerClass));
          return i < 0 ? Integer.MAX_VALUE : i;
        }));
    return sorted;
  }

  public static String orderId(AbilityInfo info, ClassInfo playerClass) {
    return (owner(info, playerClass) + "/" + info.name()).toLowerCase(Locale.ROOT);
  }

  public static String owner(AbilityInfo info, ClassInfo playerClass) {
    return info.className().orElse(playerClass.name());
  }

  public float smoothCooldown(String name, int ticks, long now) {
    return state(name).cooldown.smooth(ticks, now);
  }

  public float smoothDuration(String name, int ticks, long now) {
    return state(name).duration.smooth(ticks, now);
  }
}
