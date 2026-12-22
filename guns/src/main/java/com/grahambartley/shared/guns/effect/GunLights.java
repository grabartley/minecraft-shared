package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.rule.LightSpot;
import com.grahambartley.shared.guns.rule.Sight;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class GunLights {

  static final int EVENT_TICKS = 5;

  private static Map<ServerWorld, Map<BlockPos, Integer>> wanted = new HashMap<>();
  private static Map<ServerWorld, Map<BlockPos, Integer>> placed = new HashMap<>();

  private GunLights() {}

  static void shine(final LivingEntity holder, final Hand hand, final GunEffects.Light light) {
    if (!(holder.getWorld() instanceof ServerWorld world)) {
      return;
    }
    final Beam beam = Beam.blocks(holder, hand, light.range(), 1.0F);
    LightSpot.find(holder.getEyePos(), beam.to(), pos -> GunLightBlock.fits(world, pos))
        .ifPresent(
            pos ->
                wanted
                    .computeIfAbsent(world, key -> new HashMap<>())
                    .merge(pos, light.level(), Math::max));
    if (holder.age % EVENT_TICKS == 0) {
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
              && LaserBeams.clear(holder, eye, body);
        });
  }

  public static void settle() {
    final Map<ServerWorld, Map<BlockPos, Integer>> next = wanted;
    final Map<ServerWorld, Map<BlockPos, Integer>> before = placed;
    wanted = new HashMap<>();
    placed = next;
    final Set<ServerWorld> worlds = new HashSet<>(before.keySet());
    worlds.addAll(next.keySet());
    for (final ServerWorld world : worlds) {
      final Map<BlockPos, Integer> lights = next.getOrDefault(world, Map.of());
      before.getOrDefault(world, Map.of()).keySet().stream()
          .filter(pos -> !lights.containsKey(pos))
          .forEach(pos -> GunLightBlock.douse(world, pos));
      lights.forEach((pos, level) -> GunLightBlock.light(world, pos, level));
    }
  }

  static boolean keeps(final ServerWorld world, final BlockPos pos) {
    return placed.getOrDefault(world, Map.of()).containsKey(pos);
  }

  public static void clear() {
    wanted = new HashMap<>();
    settle();
  }
}
