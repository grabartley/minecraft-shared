package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.rule.Segment;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

final class NearMisses {

  private static final double WITHIN = 2.0;
  private static final double WORTH_CHECKING = WITHIN + 0.5;

  private final Set<UUID> done = new HashSet<>();

  void leaveOut(@Nullable final Entity entity) {
    if (entity != null) {
      done.add(entity.getUuid());
    }
  }

  void passed(
      final ServerWorld world,
      final Identifier sound,
      final Vec3d from,
      final List<Vec3d> ends,
      final boolean fliesOn) {
    for (final ServerPlayerEntity player : world.getPlayers()) {
      if (done.contains(player.getUuid()) || !player.isAlive() || player.isSpectator()) {
        continue;
      }
      final Optional<Vec3d> heard = heardAt(player.getBoundingBox(), from, ends);
      if (heard.isEmpty() || comesCloser(heard.get(), ends.getFirst(), fliesOn)) {
        continue;
      }
      done.add(player.getUuid());
      GunNoise.toPlayer(player, heard.get(), sound);
    }
  }

  static Optional<Vec3d> heardAt(final Box body, final Vec3d from, final List<Vec3d> ends) {
    final Box around = body.expand(WORTH_CHECKING);
    return ends.stream()
        .filter(end -> around.intersects(new Box(from, end)))
        .map(end -> Segment.nearest(body, from, end))
        .min(Comparator.comparingDouble(body::squaredMagnitude))
        .filter(at -> body.squaredMagnitude(at) <= WITHIN * WITHIN);
  }

  static boolean comesCloser(final Vec3d at, final Vec3d end, final boolean fliesOn) {
    return fliesOn && at.squaredDistanceTo(end) < 1.0E-6;
  }
}
