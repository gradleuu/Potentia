package io.max.potentia.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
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

  @SerialEntry public boolean enabled = true;
  @SerialEntry public boolean hideAbilityMessages = true;
  @SerialEntry public boolean inFrontOfChat = false;
  @SerialEntry public boolean tooltips = true;
  @SerialEntry public boolean debugOverlay = false;

  @SerialEntry public boolean horizontal = true;
  @SerialEntry public float positionRelativeX = 0.5f;
  @SerialEntry public float positionRelativeY = 1f;
  @SerialEntry public int positionOffsetX = 0;
  @SerialEntry public int positionOffsetY = -73;
  @SerialEntry public float positionAlignX = 0.5f;
  @SerialEntry public float positionAlignY = 1f;
  @SerialEntry public int iconSize = 32;
  @SerialEntry public int iconGap = 0;
  @SerialEntry public boolean ascendingRenderOrder = false;

  @SerialEntry public List<String> order = new ArrayList<>();

  @SerialEntry public boolean showPassives = true;
  @SerialEntry public boolean showOnlyOnCooldown = false;
  @SerialEntry public boolean condenseOnlyOnCooldown = false;
  @SerialEntry public boolean alwaysShowAbilitiesWithCharges = false;

  @SerialEntry public boolean showCooldownText = true;
  @SerialEntry public TextPosition cooldownTextPosition = TextPosition.CENTER;
  @SerialEntry public int tenthsBelowSeconds = 9;
  @SerialEntry public Color textColor = new Color(0xEEEEEE);
  @SerialEntry public int textOffset = 4;

  @SerialEntry public DurationMode durationMode = DurationMode.BAR;
  @SerialEntry public DurationBarSide durationBarSide = DurationBarSide.FOLLOW;
  @SerialEntry public int durationBarOffsetX = 2;
  @SerialEntry public int durationBarOffsetY = -20;

  @SerialEntry public boolean resizeWhenReady = false;
  @SerialEntry public float readyFlashIntensity = 0f;
  @SerialEntry public float readySoundVolume = 0f;
  @SerialEntry public float readySoundPitchMin = 1f;
  @SerialEntry public float readySoundPitchMax = 1f;
  @SerialEntry public boolean readySoundAlternative = false;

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
