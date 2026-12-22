package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Hands;
import com.grahambartley.shared.gore.mixin.MobEntityAccessor;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class LostHands {

  private LostHands() {}

  public static void onCut(final LivingEntity entity, final BodyState before, final BodyPart part) {
    if (part != BodyPart.RIGHT_ARM && part != BodyPart.LEFT_ARM) {
      return;
    }
    final Hand lost = HandRules.handOn(Hands.natural(entity), before, part);
    release(entity, take(entity, lost), lost);
    if (HandRules.carriesAcross(entity instanceof PlayerEntity, lost, Bodies.state(entity))) {
      entity.setStackInHand(Hand.MAIN_HAND, take(entity, Hand.OFF_HAND));
    }
  }

  public static void tick(final LivingEntity entity) {
    if (HandRules.bothArms(Bodies.state(entity)) || entity.getOffHandStack().isEmpty()) {
      return;
    }
    final ItemStack held = take(entity, Hand.OFF_HAND);
    if (entity instanceof PlayerEntity player) {
      player.getInventory().insertStack(held);
    }
    release(entity, held, Hand.OFF_HAND);
  }

  private static ItemStack take(final LivingEntity entity, final Hand hand) {
    final ItemStack held = entity.getStackInHand(hand);
    entity.setStackInHand(hand, ItemStack.EMPTY);
    return held;
  }

  private static void release(final LivingEntity entity, final ItemStack stack, final Hand hand) {
    if (stack.isEmpty()
        || !HandRules.dropsLostItem(entity instanceof PlayerEntity, dropChance(entity, hand))) {
      return;
    }
    if (entity instanceof PlayerEntity player) {
      player.dropItem(stack, true, false);
    } else {
      entity.dropStack(stack);
    }
  }

  private static float dropChance(final LivingEntity entity, final Hand hand) {
    return entity instanceof MobEntity mob
        ? ((MobEntityAccessor) mob)
            .gbGore$dropChance(
                hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND)
        : 1.0F;
  }
}
