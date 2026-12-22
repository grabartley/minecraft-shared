package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Hands;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;

public final class HandRules {

  private HandRules() {}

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
    return arm == BodyPart.arm(Hands.mainArm(natural, body)) ? Hand.MAIN_HAND : Hand.OFF_HAND;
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
