package com.grahambartley.shared.animation.client.pose;

import java.util.Arrays;
import java.util.stream.Collectors;
import net.minecraft.util.Arm;

public final class Bones {

  public static final String ROOT = "root";
  public static final String BODY = "body";
  public static final String HEAD = "head";

  private static final String RIGHT = "right";
  private static final String LEFT = "left";
  private static final String WORD_BREAK = "_";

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
    return Arrays.stream(bone.split(WORD_BREAK, -1))
        .map(Bones::otherSide)
        .collect(Collectors.joining(WORD_BREAK));
  }

  private static String otherSide(final String word) {
    return switch (word) {
      case RIGHT -> LEFT;
      case LEFT -> RIGHT;
      default -> word;
    };
  }

  private static String name(final Arm side) {
    return side == Arm.RIGHT ? RIGHT : LEFT;
  }
}
