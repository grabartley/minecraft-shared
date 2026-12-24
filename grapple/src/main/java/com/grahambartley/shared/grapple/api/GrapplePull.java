package com.grahambartley.shared.grapple.api;

import java.util.Objects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public record GrapplePull(
    Identifier id,
    BlockPos block,
    Vec3d target,
    GrappleArrival arrival,
    double topSpeed,
    double acceleration,
    double range,
    boolean sparesFall) {

  public GrapplePull {
    Objects.requireNonNull(id, "A pull needs an id, so its mod can tell it from other pulls");
    Objects.requireNonNull(target, "A pull needs a target point");
    Objects.requireNonNull(arrival, "A pull needs a way to arrive");
    block = block.toImmutable();
    if (!Double.isFinite(topSpeed) || !Double.isFinite(acceleration) || !Double.isFinite(range)) {
      throw new IllegalArgumentException(
          "The speed, acceleration and range of the pull " + id + " must be finite numbers");
    }
  }

  public static GrapplePull shortOf(
      final Identifier id,
      final BlockPos block,
      final double topSpeed,
      final double acceleration,
      final double range) {
    return new GrapplePull(
        id,
        block,
        Vec3d.ofCenter(block),
        GrappleArrival.SHORT_OF_TARGET,
        topSpeed,
        acceleration,
        range,
        false);
  }

  public static GrapplePull onto(
      final Identifier id,
      final GrappleLedge ledge,
      final double topSpeed,
      final double acceleration,
      final double range) {
    return new GrapplePull(
        id,
        ledge.block(),
        ledge.edge(),
        GrappleArrival.ONTO_LEDGE,
        topSpeed,
        acceleration,
        range,
        false);
  }

  public GrapplePull sparingFall() {
    return new GrapplePull(id, block, target, arrival, topSpeed, acceleration, range, true);
  }
}
