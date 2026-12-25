package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.particle.DecalSurface;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

final class WoundTrail {

  static final int REACH = 1;
  static final double FULL_SPACING = 1.0;
  static final double REDUCED_SPACING = 2.0;
  static final int SPLAT_BUDGET = 8;

  private final Int2ObjectOpenHashMap<Vec3d> lastSplat = new Int2ObjectOpenHashMap<>();
  private final Int2ObjectOpenHashMap<Vec3d> seen = new Int2ObjectOpenHashMap<>();
  private ClientWorld world;
  private int laid;

  void begin(final ClientWorld current) {
    if (current != world) {
      lastSplat.clear();
      world = current;
    }
    seen.clear();
    laid = 0;
  }

  void follow(
      final MinecraftClient client,
      final LivingEntity living,
      final GoreLevel gore,
      final ParticlesMode particles) {
    final Vec3d last = lastSplat.get(living.getId());
    final boolean due =
        due(
            gore,
            particles,
            last == null ? Double.MAX_VALUE : last.squaredDistanceTo(living.getPos()));
    if (due && affordable(laid)) {
      splat(client, living, gore);
      laid++;
      seen.put(living.getId(), living.getPos());
    } else if (last != null) {
      seen.put(living.getId(), last);
    }
  }

  void end() {
    lastSplat.clear();
    lastSplat.putAll(seen);
  }

  private void splat(
      final MinecraftClient client, final LivingEntity living, final GoreLevel gore) {
    final double spread = living.getWidth() / 2.0;
    final Vec3d spot =
        living
            .getPos()
            .add(
                (world.random.nextDouble() - 0.5) * spread,
                0.0,
                (world.random.nextDouble() - 0.5) * spread);
    DecalSurface.floorBelow(world, spot, REACH)
        .ifPresent(
            floor ->
                BloodParticleFactories.spawnSplat(
                    client, floor, Direction.UP, SplatterLook.of(gore), false));
  }

  static boolean affordable(final int laid) {
    return laid < SPLAT_BUDGET;
  }

  static boolean due(
      final GoreLevel gore, final ParticlesMode particles, final double walkedSquared) {
    if (!BloodFx.drawn(gore, particles)) {
      return false;
    }
    final double spacing =
        (gore == GoreLevel.FULL ? FULL_SPACING : REDUCED_SPACING)
            * (particles == ParticlesMode.ALL ? 1.0 : 1.5);
    return walkedSquared >= spacing * spacing;
  }
}
