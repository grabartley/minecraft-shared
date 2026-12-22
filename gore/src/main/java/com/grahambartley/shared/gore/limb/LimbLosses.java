package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Hands;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.util.Arm;

public final class LimbLosses {

  private LimbLosses() {}

  public static Set<LimbLoss> of(final BodyState body, final Arm natural, final boolean flying) {
    final Set<LimbLoss> losses = EnumSet.noneOf(LimbLoss.class);
    if (!flying && CrawlRules.legless(body)) {
      losses.add(LimbLoss.BOTH_LEGS);
      if (!HandRules.anyArm(body)) {
        losses.add(LimbLoss.CRAWL_NO_ARMS);
      } else if (!HandRules.bothArms(body)) {
        losses.add(LimbLoss.CRAWL_ONE_ARM);
      }
    } else if (!flying && body.legLost()) {
      losses.add(LimbLoss.ONE_LEG);
    }
    if (!HandRules.anyArm(body)) {
      losses.add(LimbLoss.BOTH_ARMS);
    } else if (HandRules.fightsOffHand(natural, body)) {
      losses.add(LimbLoss.MAIN_ARM);
    } else if (!HandRules.bothArms(body)) {
      losses.add(LimbLoss.OFF_ARM);
    }
    if (!flying && (body.replaced(BodyPart.RIGHT_LEG) || body.replaced(BodyPart.LEFT_LEG))) {
      losses.add(LimbLoss.REPLACED_LEG);
    }
    if (body.replaced(BodyPart.arm(Hands.mainArm(natural, body)))) {
      losses.add(LimbLoss.REPLACED_ARM);
    }
    return losses;
  }
}
