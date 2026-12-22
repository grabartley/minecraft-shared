package com.grahambartley.shared.animation.client.pose;

import net.minecraft.util.Arm;

public final class Bones {

  public static final String ROOT = "root";
  public static final String BODY = "body";
  public static final String HEAD = "head";

  private static final String RIGHT = "right";
  private static final String LEFT = "left";

  private Bones() {}

  public static String arm(final Arm side) {
    return name(side) + "_arm";
  }

  public static String leg(final Arm side) {
    return name(side) + "_leg";
  }

  public static String hand(final Arm side) {
    return name(side) + "_hand";
  }

  public static String item(final Arm side) {
    return "item_" + name(side);
  }

  public static boolean ofArm(final String bone, final Arm side) {
    return bone.equals(arm(side)) || bone.equals(hand(side)) || bone.equals(item(side));
  }

  public static String mirrored(final String bone) {
    if (bone.contains(RIGHT)) {
      return bone.replace(RIGHT, LEFT);
    }
    return bone.replace(LEFT, RIGHT);
  }

  private static String name(final Arm side) {
    return side == Arm.RIGHT ? RIGHT : LEFT;
  }
}
