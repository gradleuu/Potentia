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
          .serializer(
              handler ->
                  GsonConfigSerializerBuilder.create(handler)
                      .setPath(
                          FabricLoader.getInstance()
                              .getConfigDir()
                              .resolve(Potentia.MOD_ID + ".json"))
                      .build())
          .build();

  public static PotentiaConfig get() {
    return HANDLER.instance();
  }

  public static void save() {
    HANDLER.save();
  }

  private static final String GENERAL = "general";
  private static final String LAYOUT = "layout";
  private static final String VISIBILITY = "visibility";
  private static final String TEXT = "text";
  private static final String DURATION = "duration";
  private static final String READY = "ready";

  public enum DurationMode {
    OFF,
    BAR,
    CIRCLE
  }

  public enum DurationBarSide {
    FOLLOW,
    HORIZONTAL,
    VERTICAL
  }

  public enum TextPosition {
    CENTER,
    CORNER
  }

  @SerialEntry
  @AutoGen(category = GENERAL)
  @TickBox
  public boolean enabled = true;
  @SerialEntry
  @AutoGen(category = GENERAL)
  @TickBox
  public boolean hideAbilityMessages = true;
  @SerialEntry
  @AutoGen(category = GENERAL)
  @TickBox
  public boolean inFrontOfChat = false;
  @SerialEntry
  @AutoGen(category = GENERAL)
  @TickBox
  public boolean tooltips = true;
  @SerialEntry
  @AutoGen(category = GENERAL)
  @TickBox
  public boolean debugOverlay = false;

  @AutoGen(category = LAYOUT)
  @EnumCycler
  public Preset preset = Preset.CUSTOM;

  @SerialEntry
  @AutoGen(category = LAYOUT)
  @TickBox
  public boolean horizontal = true;
  @SerialEntry public float positionRelativeX = 0.5f;
  @SerialEntry public float positionRelativeY = 1f;
  @SerialEntry public int positionOffsetX = 0;
  @SerialEntry public int positionOffsetY = -73;
  @SerialEntry public float positionAlignX = 0.5f;
  @SerialEntry public float positionAlignY = 1f;
  @SerialEntry
  @AutoGen(category = LAYOUT)
  @IntSlider(min = 8, max = 64, step = 1)
  public int iconSize = 32;
  @SerialEntry
  @AutoGen(category = LAYOUT)
  @IntSlider(min = -8, max = 32, step = 1)
  public int iconGap = 0;
  @SerialEntry
  @AutoGen(category = LAYOUT)
  @TickBox
  public boolean ascendingRenderOrder = false;

  @SerialEntry public List<String> order = new ArrayList<>();
  @SerialEntry public boolean ummImportOffered = false;

  @SerialEntry
  @AutoGen(category = VISIBILITY)
  @TickBox
  public boolean showPassives = true;
  @SerialEntry
  @AutoGen(category = VISIBILITY)
  @TickBox
  public boolean showOnlyOnCooldown = false;
  @SerialEntry
  @AutoGen(category = VISIBILITY)
  @TickBox
  public boolean condenseOnlyOnCooldown = false;
  @SerialEntry
  @AutoGen(category = VISIBILITY)
  @TickBox
  public boolean alwaysShowAbilitiesWithCharges = false;

  @SerialEntry
  @AutoGen(category = TEXT)
  @TickBox
  public boolean showCooldownText = true;
  @SerialEntry
  @AutoGen(category = TEXT)
  @EnumCycler
  public TextPosition cooldownTextPosition = TextPosition.CENTER;
  @SerialEntry
  @AutoGen(category = TEXT)
  @IntSlider(min = 0, max = 60, step = 1)
  public int tenthsBelowSeconds = 9;
  @SerialEntry
  @AutoGen(category = TEXT)
  @ColorField
  public Color textColor = new Color(0xEEEEEE);
  @SerialEntry
  @AutoGen(category = TEXT)
  @IntSlider(min = 0, max = 16, step = 1)
  public int textOffset = 4;

  @SerialEntry
  @AutoGen(category = DURATION)
  @TickBox
  public boolean showDurationText = true;

  @SerialEntry
  @AutoGen(category = DURATION)
  @EnumCycler
  public DurationMode durationMode = DurationMode.BAR;
  @SerialEntry
  @AutoGen(category = DURATION)
  @EnumCycler
  public DurationBarSide durationBarSide = DurationBarSide.FOLLOW;
  @SerialEntry
  @AutoGen(category = DURATION)
  @IntSlider(min = -32, max = 32, step = 1)
  public int durationBarOffsetX = 2;
  @SerialEntry
  @AutoGen(category = DURATION)
  @IntSlider(min = -32, max = 32, step = 1)
  public int durationBarOffsetY = -20;

  @SerialEntry
  @AutoGen(category = READY)
  @TickBox
  public boolean resizeWhenReady = false;
  @SerialEntry
  @AutoGen(category = READY)
  @FloatSlider(min = 0, max = 1, step = 0.01f, format = "%.2f")
  public float readyFlashIntensity = 0f;
  @SerialEntry
  @AutoGen(category = READY)
  @FloatSlider(min = 0, max = 1, step = 0.01f, format = "%.2f")
  public float readySoundVolume = 0f;
  @SerialEntry
  @AutoGen(category = READY)
  @FloatSlider(min = 0, max = 2, step = 0.05f, format = "%.2f")
  public float readySoundPitchMin = 1f;
  @SerialEntry
  @AutoGen(category = READY)
  @FloatSlider(min = 0, max = 2, step = 0.05f, format = "%.2f")
  public float readySoundPitchMax = 1f;
  @SerialEntry
  @AutoGen(category = READY)
  @TickBox
  public boolean readySoundAlternative = false;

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
