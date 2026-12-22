package com.grahambartley.shared.guns.rule;

import net.minecraft.util.math.Vec3d;

public final class Sight {

  private Sight() {}

  public static boolean within(final Vec3d look, final Vec3d toward, final double halfAngle) {
    return look.normalize().dotProduct(toward.normalize()) >= Math.cos(Math.toRadians(halfAngle));
  }
}
