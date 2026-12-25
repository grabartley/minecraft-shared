package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.OwnSmokePayload;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.particle.Particle;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

public final class OwnSmoke {

  static final float EDGE = 1.0F / 3.0F;

  private static boolean leaving;

  private OwnSmoke() {}

  static void add(final MinecraftClient client, final OwnSmokePayload payload) {
    final ClientPlayNetworkHandler handler = client.getNetworkHandler();
    if (handler != null && client.world != null) {
      during(() -> handler.onParticle(payload.particles()));
    }
  }

  public static void during(final Runnable spawn) {
    leaving = true;
    try {
      spawn.run();
    } finally {
      leaving = false;
    }
  }

  public static void mark(@Nullable final Particle particle) {
    if (leaving && particle instanceof OwnSmokeParticle smoke) {
      smoke.gbGuns$leaveOwnGun();
    }
  }

  public static boolean aiming() {
    final MinecraftClient client = MinecraftClient.getInstance();
    return client.player != null
        && OwnView.of(client.player)
        && (ClientAim.wanted() || ClientAim.share() > 0.0);
  }

  public static boolean inTheWay(final Vector3fc at, final Quaternionfc facing, final float half) {
    final Matrix4f toScreen =
        new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
    return covers(toScreen, at, facing, half);
  }

  static boolean covers(
      final Matrix4fc toScreen, final Vector3fc at, final Quaternionfc facing, final float half) {
    float left = Float.POSITIVE_INFINITY;
    float right = Float.NEGATIVE_INFINITY;
    float bottom = Float.POSITIVE_INFINITY;
    float top = Float.NEGATIVE_INFINITY;
    for (int corner = 0; corner < 4; corner++) {
      final Vector3f place =
          facing
              .transform(
                  new Vector3f((corner & 1) == 0 ? -half : half, corner < 2 ? -half : half, 0.0F))
              .add(at);
      final Vector4f shown = toScreen.transform(new Vector4f(place, 1.0F));
      if (shown.w <= 0.0F) {
        return true;
      }
      left = Math.min(left, shown.x / shown.w);
      right = Math.max(right, shown.x / shown.w);
      bottom = Math.min(bottom, shown.y / shown.w);
      top = Math.max(top, shown.y / shown.w);
    }
    return left < EDGE && right > -EDGE && bottom < EDGE && top > -EDGE;
  }
}
