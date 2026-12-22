package com.grahambartley.shared.guns.client;

import net.minecraft.util.math.Vec3d;

record TracerLine(Vec3d from, Vec3d to, int ticks, int color, int age) {

  TracerLine(final Vec3d from, final Vec3d to, final int ticks, final int color) {
    this(from, to, ticks, color, 0);
  }

  TracerLine older() {
    return new TracerLine(from, to, ticks, color, age + 1);
  }

  boolean over() {
    return age >= ticks;
  }

  float alpha(final float tickDelta) {
    return Math.clamp(2.0F * (1.0F - (age + tickDelta) / ticks), 0.0F, 1.0F);
  }
}
