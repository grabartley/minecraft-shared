package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.guns.rule.Shake;
import com.grahambartley.shared.guns.settings.GunsConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

public final class CameraShake {

  static final double PERCENT = 100.0;

  private static final ShakeTrack TRACK = new ShakeTrack();

  private CameraShake() {}

  static void add(final Shake shake) {
    TRACK.add(shake);
  }

  static void tick(final MinecraftClient client) {
    if (!client.isPaused()) {
      TRACK.tick();
    }
  }

  static void reset() {
    TRACK.reset();
  }

  public static void turn(
      final MinecraftClient client, final MatrixStack matrices, final float tickDelta) {
    if (client.player == null || client.getCameraEntity() != client.player) {
      return;
    }
    final ShakeTrack.Turn turn =
        TRACK.turn(tickDelta, ClientSettings.value(GunsConfig.CAMERA_SHAKE) / PERCENT);
    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(turn.pitch()));
    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(turn.roll()));
  }
}
