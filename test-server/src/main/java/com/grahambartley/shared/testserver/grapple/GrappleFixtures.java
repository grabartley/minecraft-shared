package com.grahambartley.shared.testserver.grapple;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrappleEvents;
import com.grahambartley.shared.grapple.api.GrappleLedge;
import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.api.Grapples;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

public final class GrappleFixtures implements ModInitializer {

  public static final Item CLIMBS = Items.LEAD;
  public static final Item DRAGS = Items.STRING;
  public static final Identifier CLIMB = Identifier.of("gb_test_server", "climb");
  public static final Identifier DRAG = Identifier.of("gb_test_server", "drag");
  public static final double CLIMB_RANGE = 24.0;

  private static final double DRAG_RANGE = 64.0;
  private static final Map<UUID, List<GrappleEnding>> ENDINGS = new HashMap<>();

  @Override
  public void onInitialize() {
    GrappleEvents.ENDED.register(
        (player, pull, ending) ->
            ENDINGS.computeIfAbsent(player.getUuid(), id -> new ArrayList<>()).add(ending));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> ENDINGS.clear());
    UseItemCallback.EVENT.register(
        (user, world, hand) -> {
          if (user instanceof ServerPlayerEntity player && !player.isSpectator()) {
            use(player, player.getStackInHand(hand).getItem());
          }
          return TypedActionResult.pass(user.getStackInHand(hand));
        });
  }

  public static List<GrappleEnding> endingsOf(final ServerPlayerEntity player) {
    return List.copyOf(ENDINGS.getOrDefault(player.getUuid(), List.of()));
  }

  public static GrapplePull climb(final GrappleLedge ledge) {
    return GrapplePull.onto(CLIMB, ledge, 2.0, 0.5, CLIMB_RANGE).sparingFall();
  }

  public static GrapplePull drag(final BlockPos block) {
    return GrapplePull.shortOf(DRAG, block, 1.5, 0.15, DRAG_RANGE).sparingFall();
  }

  private static void use(final ServerPlayerEntity player, final Item item) {
    if (item == CLIMBS) {
      GrappleLedge.lookedAt(player, CLIMB_RANGE)
          .ifPresent(ledge -> Grapples.start(player, climb(ledge)));
    } else if (item == DRAGS
        && player.raycast(DRAG_RANGE, 1.0F, false) instanceof BlockHitResult hit
        && hit.getType() == HitResult.Type.BLOCK) {
      Grapples.start(player, drag(hit.getBlockPos()));
    }
  }
}
