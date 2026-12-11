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
import io.max.monumentum.api.status.PlayerStatus;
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
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

public final class AbilityTracker {
  private static final String PACK = "unofficial-monumenta-mod";
  private static final Identifier READY_SOUND = new Identifier(PACK, "cooldown_ping");
  private static final Identifier READY_SOUND_ALT = new Identifier(PACK, "cooldown_ping_alt");
  private static final Identifier FALLBACK_SOUND = new Identifier("block.note_block.pling");
  private static final Identifier FALLBACK_SOUND_ALT = new Identifier("block.note_block.bell");
  private static final long TICK_NANOS = 50_000_000L;

  public static final class State {
    long readyAtNanos = Long.MIN_VALUE;
    Set<Kind> lastKinds = Set.of();
    long lastChangeNanos = Long.MIN_VALUE;
    int changes;
    int reducedTicks;
    long reducedAtNanos = Long.MIN_VALUE;
    private int seenCooldownTicks;
    private long seenAtNanos;
  }

  private final Map<String, State> states = new HashMap<>();
  private final Random random = Random.create();
  private long lastActivityNanos = System.nanoTime();

  public void start() {
    AbilityChangeCallback.EVENT.register(this::onAbilityChange);
    ClassChangeCallback.EVENT.register((previous, current) -> rememberOrder(current));
    ClientTickEvents.END_CLIENT_TICK.register(client -> detectReductions());
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> client.execute(states::clear));
  }

  public @Nullable State find(String name) {
    return states.get(name);
  }

  public long lastActivityNanos() {
    return lastActivityNanos;
  }

  private void detectReductions() {
    long now = System.nanoTime();
    for (AbilityInfo info : currentClass().abilities()) {
      Ability ability = ability(info.name());
      if (ability == null) {
        continue;
      }
      State state = states.computeIfAbsent(info.name(), n -> new State());
      int remaining = ability.remainingCooldownTicks();
      int elapsed = (int) ((now - state.seenAtNanos) / TICK_NANOS);
      int cut = Math.max(0, state.seenCooldownTicks - elapsed) - remaining;
      if (state.seenCooldownTicks > 0 && cut >= PotentiaConfig.get().reductionMinTicks) {
        state.reducedTicks = cut;
        state.reducedAtNanos = now;
        lastActivityNanos = now;
      }
      state.seenCooldownTicks = remaining;
      state.seenAtNanos = now;
    }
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
    if (change.has(Kind.REMOVED)) {
      states.remove(change.name());
      return;
    }
    State state = states.computeIfAbsent(change.name(), n -> new State());
    state.lastKinds = change.kinds();
    state.lastChangeNanos = System.nanoTime();
    state.changes++;
    lastActivityNanos = state.lastChangeNanos;
    if (change.has(Kind.COOLDOWN_ENDED)) {
      state.readyAtNanos = state.lastChangeNanos;
      playReadySound(change.name());
    }
  }

  private void playReadySound(String name) {
    PotentiaConfig config = PotentiaConfig.get();
    ClassInfo playerClass = currentClass();
    boolean hidden = playerClass.abilities().stream()
        .anyMatch(i -> i.name().equals(name) && config.hidden.contains(orderId(i, playerClass)));
    if (!config.enabled || config.readySoundVolume <= 0 || hidden) {
      return;
    }
    List<String> names = ordered(playerClass).stream().map(AbilityInfo::name).toList();
    int index = Math.max(0, names.indexOf(name));
    float min = config.readySoundPitchMin;
    float max = config.readySoundPitchMax;
    float pitch = index == 0 ? min : min + (max - min) * index / (names.size() - 1);

    SoundManager sounds = MinecraftClient.getInstance().getSoundManager();
    Identifier sound = config.readySoundAlternative ? READY_SOUND_ALT : READY_SOUND;
    if (sounds.get(sound) == null) {
      sound = config.readySoundAlternative ? FALLBACK_SOUND_ALT : FALLBACK_SOUND;
    }
    sounds.play(
        new PositionedSoundInstance(
            sound,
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

  public static ClassInfo currentClass() {
    return MonumentumApi.find(ClassApi.class).map(ClassApi::current).orElse(ClassInfo.NONE);
  }

  public static @Nullable Ability ability(String name) {
    return MonumentumApi.find(AbilityApi.class).flatMap(api -> api.ability(name)).orElse(null);
  }

  public static PlayerStatus status() {
    return MonumentumApi.find(StatusApi.class).map(StatusApi::status).orElse(PlayerStatus.NONE);
  }

  public static List<AbilityInfo> ordered(ClassInfo playerClass) {
    List<String> order = PotentiaConfig.get().order;
    List<AbilityInfo> sorted = new ArrayList<>(playerClass.abilities());
    sorted.sort(Comparator.comparingInt(info -> {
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
}
