package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.limb.HandLimits;
import com.grahambartley.shared.gore.limb.HandRules;
import com.grahambartley.shared.gore.mixin.PlayerEntityAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

public final class Hands {

  public enum Grip {
    KEEP,
    DRAW,
    EMPTY
  }

  private Hands() {}

  public static Arm natural(final LivingEntity entity) {
    if (entity instanceof PlayerEntity player) {
      return player.getDataTracker().get(PlayerEntityAccessor.gbGore$mainArm()) == 0
          ? Arm.LEFT
          : Arm.RIGHT;
    }
    if (entity instanceof MobEntity mob) {
      return mob.isLeftHanded() ? Arm.LEFT : Arm.RIGHT;
    }
    return Arm.RIGHT;
  }

  public static Arm mainArm(final Arm natural, final BodyState body) {
    return HandRules.fightsOffHand(natural, body) ? natural.getOpposite() : natural;
  }

  public static boolean armless(final LivingEntity entity) {
    return !HandRules.anyArm(Bodies.state(entity));
  }

  public static boolean wields(final LivingEntity entity, final ItemStack stack) {
    return HandRules.wields(Bodies.state(entity), stack.isIn(HandLimits.TWO_HANDED));
  }

  public static boolean wields(final LivingEntity entity, final Item item) {
    return HandRules.wields(
        Bodies.state(entity), item.getRegistryEntry().isIn(HandLimits.TWO_HANDED));
  }

  public static Grip grip(
      final boolean armed,
      final boolean holding,
      final boolean wieldsHeld,
      final boolean wieldsKit) {
    if (!armed || (holding && wieldsHeld)) {
      return Grip.KEEP;
    }
    if (wieldsKit) {
      return Grip.DRAW;
    }
    return holding ? Grip.EMPTY : Grip.KEEP;
  }

  public static boolean holdsOffHand(final BodyState body, final boolean emptying) {
    return emptying || HandRules.bothArms(body);
  }
}
