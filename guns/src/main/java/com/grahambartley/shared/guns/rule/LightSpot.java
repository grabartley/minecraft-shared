package com.grahambartley.shared.guns.rule;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class LightSpot {

  static final double STEP = 0.25;

  private LightSpot() {}

  public static Optional<BlockPos> find(
      final Vec3d eye, final Vec3d end, final Predicate<BlockPos> free) {
    final List<Vec3d> points = Segment.points(eye, end, STEP);
    return points.reversed().stream().map(BlockPos::ofFloored).distinct().filter(free).findFirst();
  }
}
