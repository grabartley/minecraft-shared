package com.grahambartley.shared.awareness.network;

import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.Identifier;

public final class SyncSnapshot {

  private SyncSnapshot() {}

  public static Map<UUID, Map<WatcherRef, WireEntry>> of(
      final Iterable<Source> sources, final Resolver resolver, final long now) {
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot = new HashMap<>();
    for (final Source source : sources) {
      if (!source.indicatorsOn()) {
        continue;
      }
      source
          .table()
          .forEach(
              (watcher, player, value, state) -> {
                final int wireValue = SentValue.of(value);
                if (wireValue == 0) {
                  return;
                }
                resolver
                    .resolve(watcher, player)
                    .ifPresent(
                        placed ->
                            snapshot
                                .computeIfAbsent(player, unused -> new HashMap<>())
                                .merge(
                                    placed.ref(),
                                    new WireEntry(
                                        source.channel(),
                                        placed.ref(),
                                        placed.eyes(),
                                        wireValue,
                                        state),
                                    (held, next) -> next.outranks(held) ? next : held));
              },
              now);
    }
    return snapshot;
  }

  public record Source(Identifier channel, boolean indicatorsOn, PairTable<Watcher> table) {}

  @FunctionalInterface
  public interface Resolver {
    Optional<PlacedWatcher> resolve(Watcher watcher, UUID player);
  }
}
