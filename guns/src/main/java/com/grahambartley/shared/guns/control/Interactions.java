package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.effect.LightSwitch;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.mixin.ServerPlayNetworkHandlerAccessor;
import com.grahambartley.shared.guns.network.InteractPayload;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Interactions {

  static final double REACH_MARGIN = 1.0;
  static final double HIT_MARGIN = 1.0000001;

  private Interactions() {}

  public static void interact(final ServerPlayerEntity player, final InteractPayload payload) {
    if (payload.block().isPresent() && payload.sequence() >= 0) {
      player.networkHandler.updateSequence(payload.sequence());
    }
    if (player.isSpectator()) {
      return;
    }
    player.updateLastActionTime();
    if (!HeldGuns.inMainHand(player)) {
      LightSwitch.toggle(player);
      return;
    }
    final ItemStack gun = player.getMainHandStack();
    final ActionResult result = EmptyHand.use(player, () -> use(player, payload));
    if (result.isAccepted()) {
      if (result.shouldSwingHand()) {
        player.swingHand(Hand.MAIN_HAND, true);
      }
      return;
    }
    final boolean idle = result == ActionResult.PASS;
    if ((idle || offLimits(player, payload)) && !LightSwitch.toggle(player) && idle) {
      GunEvents.IDLE_INTERACT.invoker().interacted(player, gun);
    }
  }

  private static boolean offLimits(final ServerPlayerEntity player, final InteractPayload payload) {
    return payload
        .block()
        .filter(hit -> !player.getServerWorld().canPlayerModifyAt(player, hit.getBlockPos()))
        .isPresent();
  }

  public static ActionResult useEntity(
      final PlayerEntity player, final Entity entity, final Vec3d at) {
    final ActionResult result =
        entity.interactAt(player, at.subtract(entity.getPos()), Hand.MAIN_HAND);
    return result.isAccepted() ? result : player.interact(entity, Hand.MAIN_HAND);
  }

  static boolean hitsBlock(final BlockPos pos, final Vec3d at) {
    final Vec3d offset = at.subtract(Vec3d.ofCenter(pos));
    return Math.abs(offset.x) < HIT_MARGIN
        && Math.abs(offset.y) < HIT_MARGIN
        && Math.abs(offset.z) < HIT_MARGIN;
  }

  private static ActionResult use(final ServerPlayerEntity player, final InteractPayload payload) {
    if (payload.block().isPresent()) {
      return useBlock(player, payload.block().get());
    }
    if (payload.entity() == InteractPayload.NO_ENTITY) {
      return ActionResult.PASS;
    }
    return useTarget(player, payload);
  }

  private static ActionResult useBlock(final ServerPlayerEntity player, final BlockHitResult hit) {
    final ServerWorld world = player.getServerWorld();
    final BlockPos pos = hit.getBlockPos();
    if (!player.canInteractWithBlockAt(pos, REACH_MARGIN) || !hitsBlock(pos, hit.getPos())) {
      return ActionResult.FAIL;
    }
    ActionResult result = ActionResult.FAIL;
    if (pos.getY() >= world.getTopY()) {
      player.sendMessageToClient(
          Text.translatable("build.tooHigh", world.getTopY() - 1).formatted(Formatting.RED), true);
    } else if (((ServerPlayNetworkHandlerAccessor) player.networkHandler)
                .gbGuns$getRequestedTeleportPos()
            == null
        && world.canPlayerModifyAt(player, pos)) {
      final ItemStack hand = player.getMainHandStack();
      result = player.interactionManager.interactBlock(player, world, hand, Hand.MAIN_HAND, hit);
      if (result.isAccepted()) {
        Criteria.ANY_BLOCK_USE.trigger(player, pos, hand.copy());
      }
    }
    player.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos));
    player.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos.offset(hit.getSide())));
    return result;
  }

  private static ActionResult useTarget(
      final ServerPlayerEntity player, final InteractPayload payload) {
    final ServerWorld world = player.getServerWorld();
    final Entity entity = world.getEntityById(payload.entity());
    if (entity == null
        || !player.canInteractWithEntityIn(entity.getBoundingBox(), REACH_MARGIN)
        || !world.getWorldBorder().contains(entity.getBlockPos())) {
      return ActionResult.FAIL;
    }
    final ItemStack hand = player.getMainHandStack().copy();
    ActionResult result =
        UseEntityCallback.EVENT
            .invoker()
            .interact(
                player, world, Hand.MAIN_HAND, entity, new EntityHitResult(entity, payload.at()));
    if (result == ActionResult.PASS) {
      result = useEntity(player, entity, payload.at());
    }
    if (result.isAccepted()) {
      Criteria.PLAYER_INTERACTED_WITH_ENTITY.trigger(
          player, result.shouldIncrementStat() ? hand : ItemStack.EMPTY, entity);
    }
    return result;
  }
}
