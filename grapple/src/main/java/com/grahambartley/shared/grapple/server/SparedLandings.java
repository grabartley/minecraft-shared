package com.grahambartley.shared.grapple.server;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

final class SparedLandings {

  private final Map<UUID, Integer> ticksToTakeOff = new HashMap<>();

  void spare(final UUID player, final int ticksToTakeOff) {
    this.ticksToTakeOff.put(player, ticksToTakeOff);
  }

  boolean spend(final UUID player) {
    return ticksToTakeOff.remove(player) != null;
  }

  void tick(final Predicate<UUID> isHere, final Predicate<UUID> hasLanded) {
    ticksToTakeOff
        .entrySet()
        .removeIf(
            spared ->
                isHere.test(spared.getKey())
                    && spared.getValue() <= 0
                    && hasLanded.test(spared.getKey()));
    ticksToTakeOff.replaceAll(
        (player, ticks) -> isHere.test(player) ? Math.max(0, ticks - 1) : ticks);
  }

  void clear() {
    ticksToTakeOff.clear();
  }
}
