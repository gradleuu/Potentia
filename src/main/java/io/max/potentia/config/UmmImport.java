package io.max.potentia.config;

import static io.max.potentia.Potentia.LOGGER;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.max.potentia.hud.HudPosition;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

public final class UmmImport {
  private static final String COMMAND = "import_umm";
  private static final Path FILE =
      FabricLoader.getInstance().getConfigDir().resolve("unofficial-monumenta-mod.json");

  private UmmImport() {}

  public static void register() {
    ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
        dispatcher.register(literal("potentia").then(literal(COMMAND).executes(context -> {
          boolean imported = run();
          String key = imported ? "potentia.umm.imported" : "potentia.umm.failed";
          context.getSource().sendFeedback(Text.translatable(key));
          return imported ? 1 : 0;
        }))));

    ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
      PotentiaConfig config = PotentiaConfig.get();
      if (config.ummImportOffered || !Files.exists(FILE)) {
        return;
      }
      config.ummImportOffered = true;
      PotentiaConfig.save();
      ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/potentia " + COMMAND);
      Text button = Text.translatable("potentia.umm.button")
          .styled(s -> s.withColor(Formatting.GREEN).withClickEvent(click));
      client.inGameHud.getChatHud()
          .addMessage(Text.translatable("potentia.umm.prompt").append(" ").append(button));
    });
  }

  private static boolean run() {
    try {
      copy(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject());
    } catch (IOException | RuntimeException e) {
      LOGGER.warn("Can't import {}", FILE, e);
      PotentiaConfig.HANDLER.load();
      return false;
    }
    PotentiaConfig.save();
    return true;
  }

  private static void copy(JsonObject umm) {
    PotentiaConfig c = PotentiaConfig.get();
    c.enabled = bool(umm, "enabled", c.enabled);
    c.showCooldownText = bool(umm, "showCooldownAsText", c.showCooldownText);
    c.hideAbilityMessages = bool(umm, "hideAbilityRelatedMessages", c.hideAbilityMessages);
    c.inFrontOfChat = bool(umm, "inFrontOfChat", c.inFrontOfChat);
    c.tooltips = bool(umm, "tooltips", c.tooltips);
    c.durationMode = enumValue(umm, "durationRenderMode", c.durationMode);
    c.durationBarSide = enumValue(umm, "durationBar_side", c.durationBarSide);
    c.durationBarOffsetX = integer(umm, "durationBar_offsetX", c.durationBarOffsetX);
    c.durationBarOffsetY = integer(umm, "durationBar_offsetY", c.durationBarOffsetY);
    c.horizontal = bool(umm, "horizontal", c.horizontal);
    c.resizeWhenReady = bool(umm, "offCooldownResize", c.resizeWhenReady);
    c.readyFlashIntensity = decimal(umm, "offCooldownFlashIntensity", c.readyFlashIntensity);
    c.readySoundVolume = decimal(umm, "offCooldownSoundVolume", c.readySoundVolume);
    c.readySoundPitchMin = decimal(umm, "offCooldownSoundPitchMin", c.readySoundPitchMin);
    c.readySoundPitchMax = decimal(umm, "offCooldownSoundPitchMax", c.readySoundPitchMax);
    c.readySoundAlternative = bool(umm, "offCooldownSoundUseAlt", c.readySoundAlternative);
    c.iconSize = integer(umm, "iconSize", c.iconSize);
    c.iconGap = integer(umm, "iconGap", c.iconGap);
    c.textOffset = integer(umm, "textOffset", c.textOffset);
    c.ascendingRenderOrder = bool(umm, "ascendingRenderOrder", c.ascendingRenderOrder);
    c.showOnlyOnCooldown = bool(umm, "showOnlyOnCooldown", c.showOnlyOnCooldown);
    c.alwaysShowAbilitiesWithCharges =
        bool(umm, "alwaysShowAbilitiesWithCharges", c.alwaysShowAbilitiesWithCharges);
    c.condenseOnlyOnCooldown = bool(umm, "condenseOnlyOnCooldown", c.condenseOnlyOnCooldown);
    c.showPassives = bool(umm, "showPassiveAbilities", c.showPassives);
    JsonElement colour = umm.get("abilitiesDisplay_textColorRaw");
    if (colour != null && colour.isJsonPrimitive()) {
      c.textColor = new Color(colour.getAsInt() & 0xFFFFFF);
    }
    JsonElement position = umm.get("abilitiesDisplay_position");
    if (position != null && position.isJsonObject()) {
      JsonObject p = position.getAsJsonObject();
      c.setPosition(new HudPosition(
          p.get("offsetXRelative").getAsFloat(),
          p.get("offsetYRelative").getAsFloat(),
          p.get("offsetXAbsolute").getAsInt(),
          p.get("offsetYAbsolute").getAsInt(),
          p.get("alignX").getAsFloat(),
          p.get("alignY").getAsFloat()));
    }
    JsonElement order = umm.get("abilitiesDisplay_order");
    if (order != null && order.isJsonArray()) {
      List<String> ids = new ArrayList<>();
      for (JsonElement id : order.getAsJsonArray()) {
        ids.add(id.getAsString().toLowerCase(Locale.ROOT));
      }
      c.order = ids;
    }
    c.cooldownTextPosition = PotentiaConfig.TextPosition.CORNER;
    c.tenthsBelowSeconds = 0;
  }

  private static @Nullable JsonElement value(JsonObject umm, String name) {
    JsonElement e = umm.get("abilitiesDisplay_" + name);
    return e != null && e.isJsonPrimitive() ? e : null;
  }

  private static boolean bool(JsonObject umm, String name, boolean fallback) {
    JsonElement e = value(umm, name);
    return e == null ? fallback : e.getAsBoolean();
  }

  private static int integer(JsonObject umm, String name, int fallback) {
    JsonElement e = value(umm, name);
    return e == null ? fallback : e.getAsInt();
  }

  private static float decimal(JsonObject umm, String name, float fallback) {
    JsonElement e = value(umm, name);
    return e == null ? fallback : e.getAsFloat();
  }

  private static <E extends Enum<E>> E enumValue(JsonObject umm, String name, E fallback) {
    JsonElement e = value(umm, name);
    if (e == null) {
      return fallback;
    }
    try {
      return Enum.valueOf(fallback.getDeclaringClass(), e.getAsString());
    } catch (IllegalArgumentException unknown) {
      return fallback;
    }
  }
}
