package io.max.potentia.mixin;

import io.max.potentia.Potentia;
import io.max.potentia.config.PotentiaConfig;
import io.max.potentia.hud.AbilityBar;
import io.max.potentia.hud.ActionBarFilter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
  @Inject(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/gui/hud/InGameHud;renderStatusEffectOverlay(Lnet/minecraft/client/gui/DrawContext;)V",
              shift = At.Shift.BEFORE))
  private void potentia$renderBehindChat(DrawContext context, float tickDelta, CallbackInfo ci) {
    if (!PotentiaConfig.get().inFrontOfChat) {
      potentia$drawBar(context, tickDelta);
    }
  }

  @Inject(
      method = "render",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/scoreboard/Scoreboard;getObjectiveForSlot(Lnet/minecraft/scoreboard/ScoreboardDisplaySlot;)Lnet/minecraft/scoreboard/ScoreboardObjective;",
              shift = At.Shift.BEFORE),
      slice =
          @Slice(
              from =
                  @At(
                      value = "INVOKE",
                      target =
                          "Lnet/minecraft/client/gui/hud/ChatHud;render(Lnet/minecraft/client/gui/DrawContext;III)V")))
  private void potentia$renderInFrontOfChat(DrawContext context, float tickDelta, CallbackInfo ci) {
    if (PotentiaConfig.get().inFrontOfChat) {
      potentia$drawBar(context, tickDelta);
    }
  }

  @Inject(
      method = "setOverlayMessage(Lnet/minecraft/text/Text;Z)V",
      at = @At("HEAD"),
      cancellable = true)
  private void potentia$hideAbilityMessages(Text message, boolean tinted, CallbackInfo ci) {
    if (ActionBarFilter.shouldHide(message)) {
      ci.cancel();
    }
  }

  @Unique
  private static void potentia$drawBar(DrawContext context, float tickDelta) {
    AbilityBar bar = Potentia.bar();
    if (bar != null) {
      bar.render(context, tickDelta);
    }
  }
}
