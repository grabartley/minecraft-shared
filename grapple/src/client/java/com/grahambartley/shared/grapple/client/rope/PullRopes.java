package com.grahambartley.shared.grapple.client.rope;

import com.grahambartley.shared.grapple.client.api.GrappleRope;
import com.grahambartley.shared.grapple.network.PullStartedPayload;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class PullRopes {

  private static final Map<Identifier, GrappleRope> ROPES = new HashMap<>();
  private static final Map<Integer, PullStartedPayload> PULLS = new HashMap<>();

  private PullRopes() {}

  public static void register(final Identifier pullId, final GrappleRope rope) {
    if (ROPES.putIfAbsent(pullId, rope) != null) {
      throw new IllegalStateException("The pull " + pullId + " already has a rope");
    }
  }

  public static void started(final PullStartedPayload pull) {
    PULLS.put(pull.playerId(), pull);
  }

  public static void ended(final int playerId) {
    PULLS.remove(playerId);
  }

  public static void clear() {
    PULLS.clear();
  }

  public static void draw(final WorldRenderContext context) {
    for (final PullStartedPayload pull : PULLS.values()) {
      final GrappleRope rope = ROPES.get(pull.pull());
      if (rope != null
          && context.world().getEntityById(pull.playerId()) instanceof PlayerEntity player) {
        RopeDrawing.draw(context, player, pull.target(), rope);
      }
    }
  }
}
