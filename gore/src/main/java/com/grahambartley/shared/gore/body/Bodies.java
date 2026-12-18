package com.grahambartley.shared.gore.body;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import com.grahambartley.shared.gore.limb.LostHands;
import com.grahambartley.shared.gore.spray.Sprays;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class Bodies {

  public static final AttachmentType<BodyState> TYPE =
      AttachmentRegistry.create(
          Gore.id("body"),
          builder ->
              builder
                  .persistent(BodyState.CODEC)
                  .syncWith(BodyState.PACKET_CODEC, AttachmentSyncPredicate.all()));

  static final SoundEvent CUT_SOUND = SoundEvents.ENTITY_SLIME_SQUISH;
  static final float CUT_PITCH = 0.5F;

  private Bodies() {}

  public static void register() {
    ServerPlayerEvents.COPY_FROM.register(
        (oldPlayer, newPlayer, alive) -> {
          if (!alive) {
            keep(newPlayer, state(oldPlayer).afterDeath());
          }
        });
  }

  public static BodyState state(final LivingEntity entity) {
    return entity.getAttachedOrElse(TYPE, BodyState.WHOLE);
  }

  public static boolean missing(final LivingEntity entity, final BodyPart part) {
    return state(entity).missing(part);
  }

  public static void sever(final LivingEntity victim, final BodyPart part) {
    sever(victim, part, Float.NaN);
  }

  public static void sever(final LivingEntity victim, final BodyPart part, final float yaw) {
    if (victim.getWorld().isClient()) {
      return;
    }
    final BodyState before = state(victim);
    final boolean replaced = before.replaced(part);
    final BodyState after =
        before.cut(part, victim.getWorld().getTime(), replaced ? 0 : Wounds.bleedTicks(victim));
    victim.setAttached(TYPE, after);
    LostHands.onCut(victim, before, part);
    LimbPenalties.apply(victim);
    if (!replaced) {
      Sprays.sever(victim, yaw);
      victim
          .getWorld()
          .playSound(
              null, victim.getBlockPos(), CUT_SOUND, victim.getSoundCategory(), 1.0F, CUT_PITCH);
    }
    GoreEvents.CUT.invoker().cut(new GoreEvents.Severed(victim, part, before, after, replaced));
  }

  public static void restore(final LivingEntity entity) {
    entity.removeAttached(TYPE);
    LimbPenalties.apply(entity);
  }

  public static void heal(final LivingEntity entity, final BodyPart part) {
    keep(entity, state(entity).heal(part));
  }

  public static void tick(final LivingEntity entity) {
    if (entity.hasAttached(TYPE)) {
      LostHands.tick(entity);
      LimbPenalties.apply(entity);
    }
  }

  public static void keep(final LivingEntity entity, final BodyState body) {
    if (body.whole() && !body.gashed(entity.getWorld().getTime())) {
      entity.removeAttached(TYPE);
    } else {
      entity.setAttached(TYPE, body);
    }
    LimbPenalties.apply(entity);
  }
}
