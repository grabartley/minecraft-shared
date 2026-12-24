package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.network.OwnSmokePayload;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.particle.Particle;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

public final class OwnSmoke {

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
    return ClearView.covers(toScreen, at, facing, half);
  }
}
