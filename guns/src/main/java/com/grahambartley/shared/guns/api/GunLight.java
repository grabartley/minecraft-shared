package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.effect.LightSwitch;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;

public final class GunLight {

  private GunLight() {}

  public static boolean fitted(final LivingEntity holder, final Hand hand) {
    return LightSwitch.fitted(holder, hand);
  }

  public static boolean on(final LivingEntity holder, final Hand hand) {
    return fitted(holder, hand) && LightSwitch.on(holder.getStackInHand(hand));
  }

  public static boolean turn(final LivingEntity holder, final Hand hand, final boolean on) {
    return LightSwitch.turn(holder, hand, on);
  }
}
