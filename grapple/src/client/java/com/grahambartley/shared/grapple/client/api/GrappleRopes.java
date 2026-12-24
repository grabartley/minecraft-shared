package com.grahambartley.shared.grapple.client.api;

import com.grahambartley.shared.grapple.client.rope.PullRopes;
import com.grahambartley.shared.grapple.client.rope.RopeDrawing;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class GrappleRopes {

  private GrappleRopes() {}

  public static void register(final Identifier pullId, final GrappleRope rope) {
    PullRopes.register(pullId, rope);
  }

  public static void draw(
      final WorldRenderContext context,
      final PlayerEntity player,
      final Vec3d target,
      final GrappleRope rope) {
    RopeDrawing.draw(context, player, target, rope);
  }
}
