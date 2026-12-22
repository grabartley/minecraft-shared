package com.grahambartley.shared.awareness.api;

import net.minecraft.util.math.Vec3d;

public record Sighting(Vec3d at, double distance, double yawOff) {

  public double offCentre() {
    return Math.abs(yawOff);
  }
}
