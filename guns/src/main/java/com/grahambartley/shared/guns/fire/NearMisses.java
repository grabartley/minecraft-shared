package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.rule.NearMiss;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

final class NearMisses {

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
      final Optional<Vec3d> heardAt = NearMiss.heardAt(player.getBoundingBox(), from, ends);
      if (heardAt.isEmpty() || NearMiss.comesCloser(heardAt.get(), ends.getFirst(), fliesOn)) {
        continue;
      }
      done.add(player.getUuid());
      GunNoise.toPlayer(player, heardAt.get(), sound);
    }
  }
}
