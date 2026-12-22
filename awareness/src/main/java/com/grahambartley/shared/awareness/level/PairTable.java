package com.grahambartley.shared.awareness.level;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.LastSighting;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.util.math.Vec3d;

public final class PairTable<W> {

  private final FallRule fall;
  private final Map<W, Map<UUID, AwarenessLevel>> levels = new HashMap<>();

  public PairTable(final FallRule fall) {
    this.fall = fall;
  }

  public Set<Crossing> add(
      final W watcher, final UUID player, final double amount, final long now) {
    return change(watcher, player, level -> level.add(amount, now));
  }

  public Set<Crossing> set(final W watcher, final UUID player, final double value, final long now) {
    return change(watcher, player, level -> level.set(value, now));
  }

  public Set<Crossing> hold(final W watcher, final UUID player, final long ticks, final long now) {
    return change(watcher, player, level -> level.hold(ticks, now));
  }

  public Set<Crossing> holdUntilReleased(final W watcher, final UUID player, final long now) {
    return change(watcher, player, level -> level.holdUntilReleased(now));
  }

  public void saw(final W watcher, final UUID player, final Vec3d at, final long now) {
    final AwarenessLevel level = level(watcher, player);
    if (level != null) {
      level.saw(at, now);
    }
  }

  public Optional<LastSighting> lastSighting(final W watcher, final UUID player) {
    final AwarenessLevel level = level(watcher, player);
    return level == null ? Optional.empty() : level.lastSighting();
  }

  public Set<UUID> playersOf(final W watcher) {
    final Map<UUID, AwarenessLevel> byPlayer = levels.get(watcher);
    return byPlayer == null ? Set.of() : Set.copyOf(byPlayer.keySet());
  }

  public void clearBelow(final W watcher, final double value) {
    final Map<UUID, AwarenessLevel> byPlayer = levels.get(watcher);
    if (byPlayer != null) {
      byPlayer.values().removeIf(level -> level.value() < value);
      if (byPlayer.isEmpty()) {
        levels.remove(watcher);
      }
    }
  }

  public void release(final W watcher, final UUID player) {
    final AwarenessLevel level = level(watcher, player);
    if (level != null) {
      level.release();
    }
  }

  public void clear(final W watcher) {
    levels.remove(watcher);
  }

  public void clear(final W watcher, final UUID player) {
    final Map<UUID, AwarenessLevel> byPlayer = levels.get(watcher);
    if (byPlayer != null) {
      byPlayer.remove(player);
      if (byPlayer.isEmpty()) {
        levels.remove(watcher);
      }
    }
  }

  public void clearPlayer(final UUID player) {
    final Iterator<Map<UUID, AwarenessLevel>> watchers = levels.values().iterator();
    while (watchers.hasNext()) {
      final Map<UUID, AwarenessLevel> byPlayer = watchers.next();
      byPlayer.remove(player);
      if (byPlayer.isEmpty()) {
        watchers.remove();
      }
    }
  }

  public void clearAll() {
    levels.clear();
  }

  public double value(final W watcher, final UUID player) {
    final AwarenessLevel level = level(watcher, player);
    return level == null ? 0.0 : level.value();
  }

  public AwarenessState state(final W watcher, final UUID player, final long now) {
    final AwarenessLevel level = level(watcher, player);
    return level == null ? AwarenessState.CALM : level.state(now, fall);
  }

  public boolean held(final W watcher, final UUID player, final long now) {
    final AwarenessLevel level = level(watcher, player);
    return level != null && level.held(now);
  }

  public double highest(final Collection<? extends W> watchers, final UUID player) {
    double highest = 0.0;
    for (final W watcher : watchers) {
      highest = Math.max(highest, value(watcher, player));
    }
    return highest;
  }

  public void tick(final long now) {
    final Iterator<Map<UUID, AwarenessLevel>> watchers = levels.values().iterator();
    while (watchers.hasNext()) {
      final Map<UUID, AwarenessLevel> byPlayer = watchers.next();
      final Iterator<AwarenessLevel> pairs = byPlayer.values().iterator();
      while (pairs.hasNext()) {
        final AwarenessLevel level = pairs.next();
        level.tick(now, fall);
        if (level.calm()) {
          pairs.remove();
        }
      }
      if (byPlayer.isEmpty()) {
        watchers.remove();
      }
    }
  }

  public void forEachTakingCrossings(final PairVisitor<W> visitor, final long now) {
    levels.forEach(
        (watcher, byPlayer) ->
            byPlayer.forEach(
                (player, level) ->
                    visitor.visit(
                        watcher,
                        player,
                        level.value(),
                        level.state(now, fall),
                        level.takeCrossings())));
  }

  private AwarenessLevel level(final W watcher, final UUID player) {
    final Map<UUID, AwarenessLevel> byPlayer = levels.get(watcher);
    return byPlayer == null ? null : byPlayer.get(player);
  }

  private Set<Crossing> change(
      final W watcher, final UUID player, final Function<AwarenessLevel, Set<Crossing>> change) {
    final Map<UUID, AwarenessLevel> byPlayer =
        levels.computeIfAbsent(watcher, unused -> new HashMap<>());
    final AwarenessLevel level = byPlayer.computeIfAbsent(player, unused -> new AwarenessLevel());
    final Set<Crossing> crossed = change.apply(level);
    if (level.calm()) {
      byPlayer.remove(player);
      if (byPlayer.isEmpty()) {
        levels.remove(watcher);
      }
    }
    return crossed;
  }

  @FunctionalInterface
  public interface PairVisitor<W> {
    void visit(W watcher, UUID player, double value, AwarenessState state, Set<Crossing> crossed);
  }
}
