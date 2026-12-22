package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.client.mixin.ClientPlayerInteractionManagerAccessor;
import com.grahambartley.shared.guns.client.mixin.MinecraftClientAccessor;
import com.grahambartley.shared.guns.control.EmptyHand;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.network.TriggerPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public final class GunInput {

  static final int USE_COOLDOWN = 4;

  private static boolean pulled;

  private GunInput() {}

  public static boolean controls(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    return player != null
        && client.interactionManager != null
        && !player.isSpectator()
        && HeldGuns.inMainHand(player);
  }

  public static void beforeInput(final MinecraftClient client) {
    if (!controls(client)) {
      return;
    }
    while (client.options.attackKey.wasPressed()) {
      trigger(true);
    }
    if (!client.player.isUsingItem()) {
      while (client.options.useKey.wasPressed()) {
        use(client, true);
      }
    }
  }

  public static boolean heldUse(final MinecraftClient client) {
    if (!controls(client)) {
      return false;
    }
    use(client, false);
    return true;
  }

  static void tick(final MinecraftClient client) {
    if (pulled && (!controls(client) || !client.options.attackKey.isPressed())) {
      trigger(false);
    }
  }

  static void reset() {
    pulled = false;
  }

  static void interact(final MinecraftClient client) {
    if (!controls(client)) {
      return;
    }
    final ClientPlayerEntity player = client.player;
    final HitResult target = client.crosshairTarget;
    final InteractPayload payload;
    final ActionResult result;
    if (target instanceof BlockHitResult block && target.getType() == HitResult.Type.BLOCK) {
      payload = InteractPayload.block(block);
      result =
          client.world.getWorldBorder().contains(block.getBlockPos())
              ? EmptyHand.use(
                  player,
                  () ->
                      ((ClientPlayerInteractionManagerAccessor) client.interactionManager)
                          .gbGuns$interactBlockInternal(player, Hand.MAIN_HAND, block))
              : ActionResult.FAIL;
    } else if (target instanceof EntityHitResult hit && target.getType() == HitResult.Type.ENTITY) {
      final Entity entity = hit.getEntity();
      payload = InteractPayload.entity(entity.getId(), hit.getPos());
      result = EmptyHand.use(player, () -> interactEntity(player, entity, hit));
    } else {
      payload = InteractPayload.NOTHING;
      result = ActionResult.PASS;
    }
    if (ClientPlayNetworking.canSend(InteractPayload.ID)) {
      ClientPlayNetworking.send(payload);
    }
    if (result.isAccepted() && result.shouldSwingHand()) {
      player.swingHand(Hand.MAIN_HAND);
    }
  }

  private static ActionResult interactEntity(
      final ClientPlayerEntity player, final Entity entity, final EntityHitResult hit) {
    final ActionResult at =
        entity.interactAt(player, hit.getPos().subtract(entity.getPos()), Hand.MAIN_HAND);
    return at.isAccepted() ? at : player.interact(entity, Hand.MAIN_HAND);
  }

  private static void use(final MinecraftClient client, final boolean pressed) {
    ((MinecraftClientAccessor) client).gbGuns$setItemUseCooldown(USE_COOLDOWN);
    switch (HeldGuns.mainUse(client.player)) {
      case FIRE_OFF_HAND -> useItem(client, Hand.OFF_HAND);
      case AIM -> {
        if (!ClientAim.aimToggle()) {
          ClientAim.want(true);
        } else if (pressed) {
          ClientAim.want(!ClientAim.wanted());
        }
      }
      case HANDLE -> {
        if (pressed || !ClientAim.wanted()) {
          ClientAim.want(false);
          useItem(client, Hand.MAIN_HAND);
        }
      }
    }
  }

  private static void useItem(final MinecraftClient client, final Hand hand) {
    final ActionResult result = client.interactionManager.interactItem(client.player, hand);
    if (result.isAccepted()) {
      if (result.shouldSwingHand()) {
        client.player.swingHand(hand);
      }
      client.gameRenderer.firstPersonRenderer.resetEquipProgress(hand);
    }
  }

  private static void trigger(final boolean pull) {
    pulled = pull;
    if (ClientPlayNetworking.canSend(TriggerPayload.ID)) {
      ClientPlayNetworking.send(new TriggerPayload(pull));
    }
  }
}
