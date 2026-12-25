package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.rule.Segment;
import com.grahambartley.shared.guns.rule.Sight;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class GunLights {

  private static final double STEP = 0.25;

  private static Map<ServerWorld, Map<BlockPos, Lit>> wanted = new HashMap<>();
  private static Map<ServerWorld, Map<BlockPos, Lit>> placed = new HashMap<>();

  private GunLights() {}

  static void shine(final LivingEntity holder, final Hand hand, final GunEffects.Light light) {
    if (!(holder.getWorld() instanceof ServerWorld world)) {
      return;
    }
    final Beam beam = Beam.blocks(holder, hand, light.range(), 1.0F);
    spot(holder.getEyePos(), beam.to(), pos -> GunLightBlock.fits(world, pos))
        .ifPresent(pos -> want(world, pos, new Lit(holder, light.level())));
    if (HeldEffects.reports(holder)) {
      GunEvents.LIGHT
          .invoker()
          .lit(
              new GunEvents.Light(
                  holder,
                  hand,
                  holder.getStackInHand(hand),
                  beam.from(),
                  beam.to(),
                  beam.block(),
                  lit(holder, light)));
    }
  }

  static Optional<BlockPos> spot(final Vec3d eye, final Vec3d end, final Predicate<BlockPos> free) {
    final List<Vec3d> points = Segment.points(eye, end, STEP);
    return points.reversed().stream().map(BlockPos::ofFloored).distinct().filter(free).findFirst();
  }

  private static List<LivingEntity> lit(final LivingEntity holder, final GunEffects.Light light) {
    final Vec3d eye = holder.getEyePos();
    final Vec3d look = holder.getRotationVec(1.0F);
    return Creatures.near(
        holder,
        Box.of(eye, 2.0 * light.range(), 2.0 * light.range(), 2.0 * light.range()),
        living -> {
          final Vec3d body = living.getBoundingBox().getCenter();
          return body.isInRange(eye, light.range())
              && Sight.within(look, body.subtract(eye), light.cone())
              && Beam.clear(holder, eye, body);
        });
  }

  public static void settle() {
    final Map<ServerWorld, Map<BlockPos, Lit>> before = placed;
    before.forEach(
        (world, lights) ->
            lights.forEach(
                (pos, lit) -> {
                  if (lit.frozen(world)) {
                    want(world, pos, lit);
                  }
                }));
    final Map<ServerWorld, Map<BlockPos, Lit>> next = wanted;
    wanted = new HashMap<>();
    placed = next;
    final Set<ServerWorld> worlds = new HashSet<>(before.keySet());
    worlds.addAll(next.keySet());
    for (final ServerWorld world : worlds) {
      final Map<BlockPos, Lit> lights = next.getOrDefault(world, Map.of());
      before.getOrDefault(world, Map.of()).keySet().stream()
          .filter(pos -> !lights.containsKey(pos))
          .forEach(pos -> GunLightBlock.douse(world, pos));
      lights.forEach((pos, lit) -> GunLightBlock.light(world, pos, lit.level()));
    }
  }

  static boolean keeps(final ServerWorld world, final BlockPos pos) {
    return placed.getOrDefault(world, Map.of()).containsKey(pos);
  }

  public static void clear() {
    placed.forEach(
        (world, lights) -> lights.keySet().forEach(pos -> GunLightBlock.douse(world, pos)));
    wanted = new HashMap<>();
    placed = new HashMap<>();
  }

  private static void want(final ServerWorld world, final BlockPos pos, final Lit lit) {
    wanted.computeIfAbsent(world, key -> new HashMap<>()).merge(pos, lit, Lit::brighter);
  }

  private record Lit(LivingEntity holder, int level) {

    Lit brighter(final Lit other) {
      return other.level > level ? other : this;
    }

    boolean frozen(final ServerWorld world) {
      return holder.isAlive()
          && holder.getWorld() == world
          && world.getTickManager().shouldSkipTick(holder);
    }
  }
}
