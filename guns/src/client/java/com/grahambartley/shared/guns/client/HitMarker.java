package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.network.HitMarkPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;

final class HitMarker {

  static final int SIZE = 15;

  private static final HitMarkTimer TIMER = new HitMarkTimer();

  private HitMarker() {}

  static void register() {
    HudRenderCallback.EVENT.register(HitMarker::render);
  }

  static void show(final MinecraftClient client, final HitMarkPayload payload) {
    TIMER.show(payload.mark());
    if (!GunNoise.silent(payload.sound())) {
      client
          .getSoundManager()
          .play(PositionedSoundInstance.master(SoundEvent.of(payload.sound()), 1.0F, 1.0F));
    }
  }

  static void tick(final MinecraftClient client) {
    if (!client.isPaused()) {
      TIMER.tick();
    }
  }

  static void reset() {
    TIMER.reset();
  }

  private static void render(final DrawContext context, final RenderTickCounter counter) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.options.hudHidden || !client.options.getPerspective().isFirstPerson()) {
      return;
    }
    TIMER
        .shown(counter.getTickDelta(false))
        .ifPresent(
            mark -> {
              RenderSystem.enableBlend();
              context.drawGuiTexture(
                  Guns.id("crosshair/" + mark.name().toLowerCase(Locale.ROOT)),
                  context.getScaledWindowWidth() / 2 - SIZE / 2,
                  context.getScaledWindowHeight() / 2 - SIZE / 2,
                  SIZE,
                  SIZE);
              RenderSystem.disableBlend();
            });
  }
}
