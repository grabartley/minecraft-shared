package com.grahambartley.shared.awareness.api;

import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class SightRange {

  public static final double FULL = 16.0;
  public static final double NIGHT = 12.0;
  public static final double SNEAKING = 8.0;
  public static final double INVISIBLE = 3.0;
  public static final long NIGHT_FROM = 13000L;
  public static final long NIGHT_UNTIL = 23000L;

  private static final long TICKS_PER_DAY = 24000L;

  private SightRange() {}

  public static double of(
      final double base, final boolean sneaking, final boolean invisible, final boolean glowing) {
    if (glowing) {
      return FULL;
    }
    double range = base;
    if (sneaking) {
      range = Math.min(range, SNEAKING);
    }
    if (invisible) {
      range = Math.min(range, INVISIBLE);
    }
    return range;
  }

  public static double of(final double base, final PlayerEntity player) {
    return of(
        base,
        player.isSneaking(),
        player.hasStatusEffect(StatusEffects.INVISIBILITY),
        player.hasStatusEffect(StatusEffects.GLOWING));
  }

  public static boolean night(final long timeOfDay) {
    final long time = Math.floorMod(timeOfDay, TICKS_PER_DAY);
    return time >= NIGHT_FROM && time <= NIGHT_UNTIL;
  }

  public static boolean nightOutdoors(final World world, final Vec3d eye) {
    return night(world.getTimeOfDay()) && world.isSkyVisible(BlockPos.ofFloored(eye));
  }
}
