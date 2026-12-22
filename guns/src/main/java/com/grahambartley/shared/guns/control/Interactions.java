package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.InteractPayload;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;

public final class Interactions {

  static final double REACH_MARGIN = 1.0;

  private Interactions() {}

  public static void interact(final ServerPlayerEntity player, final InteractPayload payload) {
    if (!HeldGuns.inMainHand(player) || player.isSpectator()) {
      return;
    }
    player.updateLastActionTime();
    final ItemStack gun = player.getMainHandStack();
    final ActionResult result = EmptyHand.use(player, () -> use(player, payload));
    if (result.isAccepted()) {
      if (result.shouldSwingHand()) {
        player.swingHand(Hand.MAIN_HAND, true);
      }
      return;
    }
    GunEvents.IDLE_INTERACT.invoker().interacted(player, gun);
  }

  private static ActionResult use(final ServerPlayerEntity player, final InteractPayload payload) {
    final ServerWorld world = player.getServerWorld();
    if (payload.block().isPresent()) {
      final BlockHitResult hit = payload.block().get();
      if (!player.canInteractWithBlockAt(hit.getBlockPos(), REACH_MARGIN)
          || !world.getWorldBorder().contains(hit.getBlockPos())) {
        return ActionResult.PASS;
      }
      return player.interactionManager.interactBlock(
          player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
    }
    final Entity entity = world.getEntityById(payload.entity());
    if (entity == null
        || !player.canInteractWithEntityIn(entity.getBoundingBox(), REACH_MARGIN)
        || !world.getWorldBorder().contains(entity.getBlockPos())) {
      return ActionResult.PASS;
    }
    final ActionResult event =
        UseEntityCallback.EVENT
            .invoker()
            .interact(
                player, world, Hand.MAIN_HAND, entity, new EntityHitResult(entity, payload.at()));
    if (event != ActionResult.PASS) {
      return event;
    }
    final ActionResult at =
        entity.interactAt(player, payload.at().subtract(entity.getPos()), Hand.MAIN_HAND);
    return at.isAccepted() ? at : player.interact(entity, Hand.MAIN_HAND);
  }
}
