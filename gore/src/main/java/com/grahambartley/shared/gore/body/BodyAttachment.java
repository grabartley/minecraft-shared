package com.grahambartley.shared.gore.body;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.limb.LimbModifiers;
import com.grahambartley.shared.gore.limb.LostHands;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.entity.LivingEntity;

public final class BodyAttachment {

  public static final AttachmentType<BodyState> TYPE =
      AttachmentRegistry.create(
          Gore.id("body"),
          builder ->
              builder
                  .persistent(BodyState.CODEC)
                  .syncWith(BodyState.PACKET_CODEC, AttachmentSyncPredicate.all()));

  private BodyAttachment() {}

  public static void register() {
    ServerPlayerEvents.COPY_FROM.register(
        (oldPlayer, newPlayer, alive) -> {
          if (!alive) {
            Bodies.keep(newPlayer, Bodies.state(oldPlayer).afterDeath());
          }
        });
  }

  public static void tick(final LivingEntity entity) {
    if (entity.hasAttached(TYPE)) {
      LostHands.tick(entity);
      LimbModifiers.apply(entity);
      return;
    }
    LimbModifiers.stopBarredSprint(entity);
  }
}
