package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.bleed.Bleeding;
import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.limb.LimbModifiers;
import com.grahambartley.shared.gore.limb.LostHands;
import com.grahambartley.shared.gore.spray.SprayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class Bodies {

  static final SoundEvent CUT_SOUND = SoundEvents.ENTITY_SLIME_SQUISH;
  static final float CUT_PITCH = 0.5F;

  private Bodies() {}

  public static BodyState state(final LivingEntity entity) {
    return entity.getAttachedOrElse(BodyAttachment.TYPE, BodyState.WHOLE);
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
        before.cut(part, victim.getWorld().getTime(), replaced ? 0 : Bleeding.bleedTicks(victim));
    victim.setAttached(BodyAttachment.TYPE, after);
    LostHands.onCut(victim, before, part);
    LimbModifiers.apply(victim);
    if (!replaced) {
      SprayNetworking.sever(victim, yaw);
      victim
          .getWorld()
          .playSound(
              null, victim.getBlockPos(), CUT_SOUND, victim.getSoundCategory(), 1.0F, CUT_PITCH);
    }
    GoreEvents.CUT.invoker().cut(new GoreEvents.Severed(victim, part, before, after, replaced));
  }

  public static void restore(final LivingEntity entity) {
    entity.removeAttached(BodyAttachment.TYPE);
    LimbModifiers.apply(entity);
  }

  public static void heal(final LivingEntity entity, final BodyPart part) {
    keep(entity, state(entity).heal(part));
  }

  public static void keep(final LivingEntity entity, final BodyState body) {
    if (body.whole() && !body.gashed(entity.getWorld().getTime())) {
      entity.removeAttached(BodyAttachment.TYPE);
    } else {
      entity.setAttached(BodyAttachment.TYPE, body);
    }
    LimbModifiers.apply(entity);
  }
}
