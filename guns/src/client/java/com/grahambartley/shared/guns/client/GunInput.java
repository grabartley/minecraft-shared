package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.client.mixin.ClientPlayerInteractionManagerAccessor;
import com.grahambartley.shared.guns.client.mixin.ClientWorldAccessor;
import com.grahambartley.shared.guns.client.mixin.MinecraftClientAccessor;
import com.grahambartley.shared.guns.control.EmptyHand;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.network.TriggerPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public final class GunInput {

  static final int USE_COOLDOWN = 4;

  private static final SprintHold HOLD = new SprintHold();

  private static boolean useSpent;

  private GunInput() {}

  public static boolean controls(final MinecraftClient client) {
    final ClientPlayerEntity player = client.player;
    return player != null
        && client.interactionManager != null
        && !player.isSpectator()
        && HeldGuns.inMainHand(player);
  }

  public static void beforeInput(final MinecraftClient client) {
    useSpent =
        spent(
            useSpent,
            client.options.useKey.isPressed(),
            client.player != null && GunHolds.is(client.player, GunHolds.Hold.CLEAN));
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

  static boolean spent(final boolean before, final boolean pressed, final boolean cleaning) {
    return pressed && (before || cleaning);
  }

  public static void used(final PlayerEntity player, final Hand hand, final ActionResult result) {
    if (hand == Hand.OFF_HAND) {
      HOLD.offHandUsed(result == ActionResult.FAIL && GunShooting.loaded(player, hand));
    }
  }

  public static boolean heldUse(final MinecraftClient client) {
    HOLD.offHandUsed(false);
    if (useSpent) {
      return true;
    }
    if (!controls(client)) {
      return false;
    }
    use(client, false);
    return true;
  }

  public static boolean playsSwap(final LivingEntity holder, final ItemStack used) {
    return !(used.getItem() instanceof GunItem) && !GunHolds.is(holder, GunHolds.Hold.CLEAN);
  }

  static void tick(final MinecraftClient client) {
    final boolean controls = controls(client);
    if (HOLD.pulled() && (!controls || !client.options.attackKey.isPressed())) {
      trigger(false);
    }
    HOLD.tick(
        controls,
        controls && ready(client),
        client.player != null
            && client.options.useKey.isPressed()
            && GunShooting.loaded(client.player, Hand.OFF_HAND));
  }

  static void reset() {
    HOLD.reset();
  }

  static boolean holdsSprint(final MinecraftClient client) {
    final boolean controls = controls(client);
    return HOLD.holds(controls, controls && ready(client));
  }

  private static boolean ready(final MinecraftClient client) {
    return HeldGuns.main(client.player)
        .map(gun -> GunReadiness.ready(client.player, Hand.MAIN_HAND, gun.stats()))
        .orElse(true);
  }

  static void interact(final MinecraftClient client) {
    if (!controls(client)) {
      if (GunKeys.offHandLight()) {
        send(InteractPayload.NOTHING);
      }
      return;
    }
    final ClientPlayerEntity player = client.player;
    final HitResult target = client.crosshairTarget;
    final ActionResult result;
    if (target instanceof BlockHitResult block && target.getType() == HitResult.Type.BLOCK) {
      result = interactBlock(client, block);
    } else if (target instanceof EntityHitResult hit && target.getType() == HitResult.Type.ENTITY) {
      final Entity entity = hit.getEntity();
      send(InteractPayload.entity(entity.getId(), hit.getPos()));
      result = EmptyHand.use(player, () -> Interactions.useEntity(player, entity, hit.getPos()));
    } else {
      send(InteractPayload.NOTHING);
      result = ActionResult.PASS;
    }
    if (result.isAccepted() && result.shouldSwingHand()) {
      player.swingHand(Hand.MAIN_HAND);
    }
  }

  private static ActionResult interactBlock(
      final MinecraftClient client, final BlockHitResult block) {
    if (!client.world.getWorldBorder().contains(block.getBlockPos())) {
      send(InteractPayload.block(block, InteractPayload.NOT_PREDICTED));
      return ActionResult.FAIL;
    }
    try (PendingUpdateManager prediction =
        ((ClientWorldAccessor) client.world).gbGuns$getPendingUpdateManager().incrementSequence()) {
      final ActionResult result =
          EmptyHand.use(
              client.player,
              () ->
                  ((ClientPlayerInteractionManagerAccessor) client.interactionManager)
                      .gbGuns$interactBlockInternal(client.player, Hand.MAIN_HAND, block));
      send(InteractPayload.block(block, prediction.getSequence()));
      return result;
    }
  }

  private static void send(final InteractPayload payload) {
    if (ClientPlayNetworking.canSend(InteractPayload.ID)) {
      ClientPlayNetworking.send(payload);
    }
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
    if (result.isAccepted() && result.shouldSwingHand()) {
      client.player.swingHand(hand);
    }
  }

  private static void trigger(final boolean pull) {
    if (pull) {
      HOLD.pull();
    } else {
      HOLD.release();
    }
    if (ClientPlayNetworking.canSend(TriggerPayload.ID)) {
      ClientPlayNetworking.send(new TriggerPayload(pull));
    }
  }
}
