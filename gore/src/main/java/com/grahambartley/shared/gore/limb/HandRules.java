package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;

public final class HandRules {

  public enum Grip {
    KEEP,
    DRAW,
    EMPTY
  }

  private HandRules() {}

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
    return emptying || bothArms(body);
  }

  public static Arm mainArm(final Arm natural, final BodyState body) {
    return fightsOffHand(natural, body) ? natural.getOpposite() : natural;
  }

  public static boolean fightsOffHand(final Arm natural, final BodyState body) {
    return body.missing(BodyPart.arm(natural))
        && !body.missing(BodyPart.arm(natural.getOpposite()));
  }

  public static boolean bothArms(final BodyState body) {
    return !body.missing(BodyPart.RIGHT_ARM) && !body.missing(BodyPart.LEFT_ARM);
  }

  public static boolean anyArm(final BodyState body) {
    return !body.missing(BodyPart.RIGHT_ARM) || !body.missing(BodyPart.LEFT_ARM);
  }

  public static Hand handOn(final Arm natural, final BodyState body, final BodyPart arm) {
    return arm == BodyPart.arm(mainArm(natural, body)) ? Hand.MAIN_HAND : Hand.OFF_HAND;
  }

  public static boolean wields(final BodyState body, final boolean twoHanded) {
    return twoHanded ? bothArms(body) && !CrawlRules.legless(body) : anyArm(body);
  }

  public static boolean aims(final boolean holding, final BodyState body, final boolean twoHanded) {
    return holding && wields(body, twoHanded);
  }

  public static boolean changesStance(final boolean aimed, final boolean aims) {
    return aimed != aims;
  }

  public static boolean strikes(final BodyState body, final boolean bitesWithoutArms) {
    return anyArm(body) || bitesWithoutArms && !body.missing(BodyPart.HEAD);
  }

  public static boolean dropsLostItem(final boolean player, final float dropChance) {
    return player || dropChance > 0.0F;
  }

  public static boolean carriesAcross(
      final boolean player, final Hand lost, final BodyState after) {
    return player && lost == Hand.MAIN_HAND && anyArm(after);
  }

  public static boolean mayUse(
      final BodyState body, final boolean twoHanded, final UseAction action) {
    return wields(body, twoHanded) || action == UseAction.EAT || action == UseAction.DRINK;
  }
}
