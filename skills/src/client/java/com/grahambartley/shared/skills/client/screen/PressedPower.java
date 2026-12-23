package com.grahambartley.shared.skills.client.screen;

import net.minecraft.util.Identifier;

record PressedPower(Identifier skill, double x, double y) {

  static final double MOVED = 3.0;

  boolean isMovedTo(final double newX, final double newY) {
    return Math.hypot(newX - x, newY - y) > MOVED;
  }
}
