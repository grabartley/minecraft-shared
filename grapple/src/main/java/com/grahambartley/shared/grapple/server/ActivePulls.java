package com.grahambartley.shared.grapple.server;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import com.grahambartley.shared.grapple.api.GrapplePull;
import com.grahambartley.shared.grapple.pull.PullSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;

final class ActivePulls {

  private final Map<UUID, ActivePull> byPlayer = new HashMap<>();
  private final Settling settling;

  ActivePulls(final Settling settling) {
    this.settling = settling;
  }

  boolean begin(final UUID player, final ActivePull pull) {
    final ActivePull replaced = byPlayer.put(player, pull);
    if (replaced != null) {
      settling.ended(player, replaced, GrappleEnding.REPLACED);
    }
    return byPlayer.get(player) == pull;
  }

  void carryOn(final UUID player, final ActivePull pull) {
    byPlayer.replace(player, pull);
  }

  boolean end(final UUID player, final GrappleEnding ending) {
    return endIf(player, pull -> true, ending);
  }

  boolean endIf(
      final UUID player, final Predicate<ActivePull> matches, final GrappleEnding ending) {
    final ActivePull pull = byPlayer.get(player);
    if (pull == null || !matches.test(pull)) {
      return false;
    }
    byPlayer.remove(player);
    settling.ended(player, pull, ending);
    return true;
  }

  Optional<ActivePull> of(final UUID player) {
    return Optional.ofNullable(byPlayer.get(player));
  }

  List<UUID> players() {
    return List.copyOf(byPlayer.keySet());
  }

  void clear() {
    byPlayer.clear();
  }

  @FunctionalInterface
  interface Settling {
    void ended(UUID player, ActivePull pull, GrappleEnding ending);
  }

  record ActivePull(ServerWorld world, Block held, PullSession session) {

    GrapplePull pull() {
      return session.pull();
    }

    boolean stillHolds() {
      return world.getBlockState(pull().block()).isOf(held);
    }

    ActivePull after(final PullSession next) {
      return new ActivePull(world, held, next);
    }
  }
}
