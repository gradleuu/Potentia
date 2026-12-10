package io.max.potentia.config;

import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.ControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import io.max.potentia.hud.EditScreen;
import java.awt.Color;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

public final class ConfigScreen {
  private ConfigScreen() {}

  public static Screen create(@Nullable Screen parent) {
    PotentiaConfig d = PotentiaConfig.HANDLER.defaults();
    return YetAnotherConfigLib.createBuilder()
        .title(Text.translatable("potentia.config.title"))
        .category(
            category("general")
                .option(bool("enabled", d.enabled, () -> c().enabled, v -> c().enabled = v))
                .option(
                    bool(
                        "hideAbilityMessages",
                        d.hideAbilityMessages,
                        () -> c().hideAbilityMessages,
                        v -> c().hideAbilityMessages = v))
                .option(
                    bool(
                        "inFrontOfChat",
                        d.inFrontOfChat,
                        () -> c().inFrontOfChat,
                        v -> c().inFrontOfChat = v))
                .option(bool("tooltips", d.tooltips, () -> c().tooltips, v -> c().tooltips = v))
                .option(
                    bool(
                        "debugOverlay",
                        d.debugOverlay,
                        () -> c().debugOverlay,
                        v -> c().debugOverlay = v))
                .option(
                    button(
                        "editPosition",
                        screen -> MinecraftClient.getInstance().setScreen(new EditScreen(screen))))
                .build())
        .category(
            category("layout")
                .option(
                    Option.<Preset>createBuilder()
                        .name(name("preset"))
                        .description(description("preset"))
                        .binding(Preset.CUSTOM, () -> Preset.CUSTOM, p -> p.applyTo(c()))
                        .controller(cycling(Preset.class))
                        .build())
                .option(
                    bool("horizontal", d.horizontal, () -> c().horizontal, v -> c().horizontal = v))
                .option(
                    slider(
                        "iconSize",
                        8,
                        64,
                        1,
                        d.iconSize,
                        () -> c().iconSize,
                        v -> c().iconSize = v))
                .option(
                    slider(
                        "iconGap", -8, 32, 1, d.iconGap, () -> c().iconGap, v -> c().iconGap = v))
                .option(
                    bool(
                        "ascendingRenderOrder",
                        d.ascendingRenderOrder,
                        () -> c().ascendingRenderOrder,
                        v -> c().ascendingRenderOrder = v))
                .option(
                    button(
                        "resetOrder",
                        screen -> {
                          c().order.clear();
                          PotentiaConfig.save();
                        }))
                .build())
        .category(
            category("visibility")
                .option(
                    bool(
                        "showPassives",
                        d.showPassives,
                        () -> c().showPassives,
                        v -> c().showPassives = v))
                .option(
                    bool(
                        "showOnlyOnCooldown",
                        d.showOnlyOnCooldown,
                        () -> c().showOnlyOnCooldown,
                        v -> c().showOnlyOnCooldown = v))
                .option(
                    bool(
                        "condenseOnlyOnCooldown",
                        d.condenseOnlyOnCooldown,
                        () -> c().condenseOnlyOnCooldown,
                        v -> c().condenseOnlyOnCooldown = v))
                .option(
                    bool(
                        "alwaysShowAbilitiesWithCharges",
                        d.alwaysShowAbilitiesWithCharges,
                        () -> c().alwaysShowAbilitiesWithCharges,
                        v -> c().alwaysShowAbilitiesWithCharges = v))
                .build())
        .category(
            category("text")
                .option(
                    bool(
                        "showCooldownText",
                        d.showCooldownText,
                        () -> c().showCooldownText,
                        v -> c().showCooldownText = v))
                .option(
                    Option.<PotentiaConfig.TextPosition>createBuilder()
                        .name(name("cooldownTextPosition"))
                        .description(description("cooldownTextPosition"))
                        .binding(
                            d.cooldownTextPosition,
                            () -> c().cooldownTextPosition,
                            v -> c().cooldownTextPosition = v)
                        .controller(cycling(PotentiaConfig.TextPosition.class))
                        .build())
                .option(
                    slider(
                        "tenthsBelowSeconds",
                        0,
                        60,
                        1,
                        d.tenthsBelowSeconds,
                        () -> c().tenthsBelowSeconds,
                        v -> c().tenthsBelowSeconds = v))
                .option(
                    Option.<Color>createBuilder()
                        .name(name("textColor"))
                        .description(description("textColor"))
                        .binding(d.textColor, () -> c().textColor, v -> c().textColor = v)
                        .controller(ColorControllerBuilder::create)
                        .build())
                .option(
                    slider(
                        "textOffset",
                        0,
                        16,
                        1,
                        d.textOffset,
                        () -> c().textOffset,
                        v -> c().textOffset = v))
                .build())
        .category(
            category("duration")
                .option(
                    Option.<PotentiaConfig.DurationMode>createBuilder()
                        .name(name("durationMode"))
                        .description(description("durationMode"))
                        .binding(d.durationMode, () -> c().durationMode, v -> c().durationMode = v)
                        .controller(cycling(PotentiaConfig.DurationMode.class))
                        .build())
                .option(
                    Option.<PotentiaConfig.DurationBarSide>createBuilder()
                        .name(name("durationBarSide"))
                        .description(description("durationBarSide"))
                        .binding(
                            d.durationBarSide,
                            () -> c().durationBarSide,
                            v -> c().durationBarSide = v)
                        .controller(cycling(PotentiaConfig.DurationBarSide.class))
                        .build())
                .option(
                    slider(
                        "durationBarOffsetX",
                        -32,
                        32,
                        1,
                        d.durationBarOffsetX,
                        () -> c().durationBarOffsetX,
                        v -> c().durationBarOffsetX = v))
                .option(
                    slider(
                        "durationBarOffsetY",
                        -32,
                        32,
                        1,
                        d.durationBarOffsetY,
                        () -> c().durationBarOffsetY,
                        v -> c().durationBarOffsetY = v))
                .build())
        .category(
            category("ready")
                .option(
                    bool(
                        "resizeWhenReady",
                        d.resizeWhenReady,
                        () -> c().resizeWhenReady,
                        v -> c().resizeWhenReady = v))
                .option(
                    percent(
                        "readyFlashIntensity",
                        d.readyFlashIntensity,
                        () -> c().readyFlashIntensity,
                        v -> c().readyFlashIntensity = v))
                .option(
                    percent(
                        "readySoundVolume",
                        d.readySoundVolume,
                        () -> c().readySoundVolume,
                        v -> c().readySoundVolume = v))
                .option(
                    pitch(
                        "readySoundPitchMin",
                        d.readySoundPitchMin,
                        () -> c().readySoundPitchMin,
                        v -> c().readySoundPitchMin = v))
                .option(
                    pitch(
                        "readySoundPitchMax",
                        d.readySoundPitchMax,
                        () -> c().readySoundPitchMax,
                        v -> c().readySoundPitchMax = v))
                .option(
                    bool(
                        "readySoundAlternative",
                        d.readySoundAlternative,
                        () -> c().readySoundAlternative,
                        v -> c().readySoundAlternative = v))
                .build())
        .save(PotentiaConfig::save)
        .build()
        .generateScreen(parent);
  }

  private static PotentiaConfig c() {
    return PotentiaConfig.get();
  }

  private static ConfigCategory.Builder category(String key) {
    return ConfigCategory.createBuilder()
        .name(Text.translatable("potentia.config.category." + key));
  }

  private static Text name(String key) {
    return Text.translatable("potentia.config." + key);
  }

  private static OptionDescription description(String key) {
    return OptionDescription.of(Text.translatable("potentia.config." + key + ".description"));
  }

  private static Option<Boolean> bool(
      String key, boolean def, Supplier<Boolean> get, Consumer<Boolean> set) {
    return Option.<Boolean>createBuilder()
        .name(name(key))
        .description(description(key))
        .binding(def, get, set)
        .controller(BooleanControllerBuilder::create)
        .build();
  }

  private static Option<Integer> slider(
      String key,
      int min,
      int max,
      int step,
      int def,
      Supplier<Integer> get,
      Consumer<Integer> set) {
    return Option.<Integer>createBuilder()
        .name(name(key))
        .description(description(key))
        .binding(def, get, set)
        .controller(o -> IntegerSliderControllerBuilder.create(o).range(min, max).step(step))
        .build();
  }

  private static Option<Float> percent(
      String key, float def, Supplier<Float> get, Consumer<Float> set) {
    return Option.<Float>createBuilder()
        .name(name(key))
        .description(description(key))
        .binding(def, get, set)
        .controller(o ->
            FloatSliderControllerBuilder.create(o)
                .range(0f, 1f)
                .step(0.01f)
                .formatValue(v -> Text.literal(Math.round(v * 100) + "%")))
        .build();
  }

  private static Option<Float> pitch(
      String key, float def, Supplier<Float> get, Consumer<Float> set) {
    return Option.<Float>createBuilder()
        .name(name(key))
        .description(description(key))
        .binding(def, get, set)
        .controller(o -> FloatSliderControllerBuilder.create(o).range(0f, 2f).step(0.05f))
        .build();
  }

  private static ButtonOption button(String key, Consumer<Screen> action) {
    return ButtonOption.createBuilder()
        .name(name(key))
        .description(description(key))
        .action((screen, option) -> action.accept(screen))
        .build();
  }

  private static <E extends Enum<E>> Function<Option<E>, ControllerBuilder<E>> cycling(
      Class<E> type) {
    return o ->
        EnumControllerBuilder.create(o)
            .enumClass(type)
            .formatValue(v ->
                Text.translatable("potentia.config.enum." + v.name().toLowerCase(Locale.ROOT)));
  }
}
