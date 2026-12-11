package io.max.potentia.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.autogen.AutoGen;
import dev.isxander.yacl3.config.v2.api.autogen.ColorField;
import dev.isxander.yacl3.config.v2.api.autogen.EnumCycler;
import dev.isxander.yacl3.config.v2.api.autogen.FloatSlider;
import dev.isxander.yacl3.config.v2.api.autogen.IntSlider;
import dev.isxander.yacl3.config.v2.api.autogen.TickBox;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import io.max.potentia.Potentia;
import io.max.potentia.hud.HudPosition;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

public class PotentiaConfig {
  public static final ConfigClassHandler<PotentiaConfig> HANDLER =
      ConfigClassHandler.createBuilder(PotentiaConfig.class)
          .id(new Identifier(Potentia.MOD_ID, "config"))
          .serializer(handler -> GsonConfigSerializerBuilder.create(handler)
              .setPath(FabricLoader.getInstance().getConfigDir().resolve(Potentia.MOD_ID + ".json"))
              .build())
          .build();

  public static PotentiaConfig get() {
    return HANDLER.instance();
  }

  public static void save() {
    HANDLER.save();
  }

  private static final String BAR = "bar";
  private static final String DETAILS = "details";
  private static final String TEXT = "text";
  private static final String DURATION = "duration";
  private static final String READY = "ready";
  private static final String PINNED = "pinned";
  private static final String UTILITY = "utility";

  public enum DurationMode {
    OFF,
    BAR,
    CIRCLE,
    CROSSHAIR
  }

  public enum DurationBarSide {
    FOLLOW,
    HORIZONTAL,
    VERTICAL
  }

  public enum DurationTextPosition {
    AUTO,
    ABOVE,
    BELOW,
    LEFT,
    RIGHT
  }

  public enum TextPosition {
    CENTER,
    CORNER
  }

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean enabled = true;

  @AutoGen(category = BAR)
  @EnumCycler
  public Preset preset = Preset.CUSTOM;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean horizontal = true;

  @SerialEntry
  @AutoGen(category = BAR)
  @IntSlider(min = 8, max = 64, step = 1)
  public int iconSize = 32;

  @SerialEntry
  @AutoGen(category = BAR)
  @IntSlider(min = -8, max = 32, step = 1)
  public int iconGap = 0;

  @SerialEntry
  @AutoGen(category = BAR, group = UTILITY)
  @IntSlider(min = 8, max = 64, step = 1)
  public int utilityIconSize = 24;

  @SerialEntry
  @AutoGen(category = BAR, group = UTILITY)
  @TickBox
  public boolean utilityHorizontal = true;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean showPassives = true;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean showOnlyOnCooldown = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean condenseOnlyOnCooldown = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean alwaysShowAbilitiesWithCharges = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean fadeWhenIdle = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @IntSlider(min = 1, max = 30, step = 1)
  public int fadeAfterSeconds = 5;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean inFrontOfChat = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean ascendingRenderOrder = false;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean hideAbilityMessages = true;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean tooltips = true;

  @SerialEntry
  @AutoGen(category = BAR)
  @TickBox
  public boolean debugOverlay = false;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @TickBox
  public boolean showCooldownText = true;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @FloatSlider(min = 0.5f, max = 2, step = 0.05f, format = "%.2fx")
  public float cooldownTextScale = 1f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @EnumCycler
  public TextPosition cooldownTextPosition = TextPosition.CENTER;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @IntSlider(min = 0, max = 60, step = 1)
  public int tenthsBelowSeconds = 9;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @ColorField
  public Color textColor = new Color(0xEEEEEE);

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @TickBox
  public boolean colorTimers = true;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @IntSlider(min = 1, max = 120, step = 1)
  public int timerFadeStartSeconds = 10;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @ColorField
  public Color timerMidColor = new Color(0xFFD966);

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @IntSlider(min = 1, max = 30, step = 1)
  public int timerFadeEndSeconds = 3;

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @ColorField
  public Color timerEndColor = new Color(0xFF7777);

  @SerialEntry
  @AutoGen(category = DETAILS, group = TEXT)
  @IntSlider(min = 0, max = 16, step = 1)
  public int textOffset = 4;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @EnumCycler
  public DurationMode durationMode = DurationMode.BAR;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @IntSlider(min = 48, max = 240, step = 1)
  public int timerBarWidth = 96;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @IntSlider(min = 0, max = 200, step = 1)
  public int timerOffsetX = 16;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @TickBox
  public boolean showDurationText = true;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @FloatSlider(min = 0.25f, max = 2, step = 0.05f, format = "%.2fx")
  public float durationTextScale = 0.5f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @EnumCycler
  public DurationTextPosition durationTextPosition = DurationTextPosition.AUTO;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @EnumCycler
  public DurationBarSide durationBarSide = DurationBarSide.FOLLOW;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @IntSlider(min = -32, max = 32, step = 1)
  public int durationBarOffsetX = 2;

  @SerialEntry
  @AutoGen(category = DETAILS, group = DURATION)
  @IntSlider(min = -32, max = 32, step = 1)
  public int durationBarOffsetY = -20;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @TickBox
  public boolean silencedBorderOnCooldown = false;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @TickBox
  public boolean grayOnCooldown = false;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @TickBox
  public boolean reductionPopups = true;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @ColorField
  public Color reductionPopupColor = new Color(0xFFFFFF);

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @IntSlider(min = 1, max = 40, step = 1)
  public int reductionMinTicks = 4;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @TickBox
  public boolean resizeWhenReady = false;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @FloatSlider(min = 0, max = 1, step = 0.01f, format = "%.2f")
  public float readyFlashIntensity = 0f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @FloatSlider(min = 0, max = 1, step = 0.01f, format = "%.2f")
  public float readySoundVolume = 0f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @FloatSlider(min = 0, max = 2, step = 0.05f, format = "%.2f")
  public float readySoundPitchMin = 1f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @FloatSlider(min = 0, max = 2, step = 0.05f, format = "%.2f")
  public float readySoundPitchMax = 1f;

  @SerialEntry
  @AutoGen(category = DETAILS, group = READY)
  @TickBox
  public boolean readySoundAlternative = false;

  @SerialEntry
  @AutoGen(category = DETAILS, group = PINNED)
  @IntSlider(min = 8, max = 64, step = 1)
  public int pinnedSize = 20;

  @SerialEntry
  @AutoGen(category = DETAILS, group = PINNED)
  @IntSlider(min = -120, max = 120, step = 1)
  public int pinnedOffsetY = 16;

  @SerialEntry
  @AutoGen(category = DETAILS, group = PINNED)
  @FloatSlider(min = 0.5f, max = 2, step = 0.05f, format = "%.2fx")
  public float pinnedCooldownTextScale = 1f;

  @SerialEntry public float positionRelativeX = 0.5f;
  @SerialEntry public float positionRelativeY = 1f;
  @SerialEntry public int positionOffsetX = 0;
  @SerialEntry public int positionOffsetY = -73;
  @SerialEntry public float positionAlignX = 0.5f;
  @SerialEntry public float positionAlignY = 1f;
  @SerialEntry public List<String> order = new ArrayList<>();
  @SerialEntry public List<String> pinned = new ArrayList<>();
  @SerialEntry public List<String> utility = new ArrayList<>();
  @SerialEntry public List<String> hidden = new ArrayList<>();
  @SerialEntry public HudPosition utilityPosition = new HudPosition(0.5f, 1, 0, -109, 0.5f, 1);
  @SerialEntry public boolean ummImportOffered = false;

  public void applyPreset() {
    preset.applyTo(this);
    preset = Preset.CUSTOM;
  }

  public HudPosition position() {
    return new HudPosition(
        positionRelativeX,
        positionRelativeY,
        positionOffsetX,
        positionOffsetY,
        positionAlignX,
        positionAlignY);
  }

  public void setPosition(HudPosition p) {
    positionRelativeX = p.relativeX();
    positionRelativeY = p.relativeY();
    positionOffsetX = p.offsetX();
    positionOffsetY = p.offsetY();
    positionAlignX = p.alignX();
    positionAlignY = p.alignY();
  }
}
