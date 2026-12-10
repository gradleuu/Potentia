package io.max.potentia.hud;

import io.max.monumentum.api.playerclass.AbilityInfo;
import io.max.monumentum.api.playerclass.ClassInfo;
import io.max.potentia.config.PotentiaConfig;
import java.util.List;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

public final class ActionBarFilter {
  private static final List<String> FIXED =
      List.of(
          "You are silenced",
          "All your cooldowns have been reset",
          "Cloak stacks:",
          "Rage:",
          "Holy energy radiates from your hands",
          "The light from your hands fades");

  private static final List<String> PER_ABILITY =
      List.of(" is now off cooldown", " has been activated", " stacks", " charges");

  private ActionBarFilter() {}

  public static boolean shouldHide(@Nullable Text message) {
    PotentiaConfig o = PotentiaConfig.get();
    if (message == null || !o.enabled || !o.hideAbilityMessages) {
      return false;
    }
    ClassInfo playerClass = AbilityTracker.currentClass();
    if (playerClass.abilities().isEmpty()) {
      return false;
    }
    String text = message.getString();
    for (String prefix : FIXED) {
      if (startsWithIgnoreCase(text, prefix)) {
        return true;
      }
    }
    for (AbilityInfo info : playerClass.abilities()) {
      for (String suffix : PER_ABILITY) {
        if (startsWithIgnoreCase(text, info.name() + suffix)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean startsWithIgnoreCase(String text, String prefix) {
    return text.regionMatches(true, 0, prefix, 0, prefix.length());
  }
}
