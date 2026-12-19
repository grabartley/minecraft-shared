package com.grahambartley.shared.awareness.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SyncPlan(List<WatcherRef> removals, List<WireEntry> updates) {

  public static SyncPlan of(
      final Map<WatcherRef, WireEntry> sent,
      final Map<WatcherRef, WireEntry> now,
      final boolean reset) {
    return reset ? removeAll(sent).then(between(Map.of(), now)) : between(sent, now);
  }

  public static SyncPlan between(
      final Map<WatcherRef, WireEntry> sent, final Map<WatcherRef, WireEntry> now) {
    final List<WireEntry> updates = new ArrayList<>();
    final List<WatcherRef> removals = new ArrayList<>();
    sent.keySet().stream().filter(ref -> !now.containsKey(ref)).forEach(removals::add);
    now.forEach(
        (ref, entry) -> {
          final WireEntry before = sent.get(ref);
          if (!entry.crossed().isEmpty()
              || before == null
              || !entry.quiet().equals(before.quiet())) {
            updates.add(entry);
          }
        });
    return new SyncPlan(List.copyOf(removals), List.copyOf(updates));
  }

  public static SyncPlan removeAll(final Map<WatcherRef, WireEntry> sent) {
    return new SyncPlan(List.copyOf(sent.keySet()), List.of());
  }

  public SyncPlan then(final SyncPlan next) {
    final List<WatcherRef> allRemovals = new ArrayList<>(removals);
    allRemovals.addAll(next.removals);
    final List<WireEntry> allUpdates = new ArrayList<>(updates);
    allUpdates.addAll(next.updates);
    return new SyncPlan(List.copyOf(allRemovals), List.copyOf(allUpdates));
  }

  public List<SyncPlan> split(final int max) {
    if (removals.size() <= max && updates.size() <= max) {
      return List.of(this);
    }
    final List<SyncPlan> parts = new ArrayList<>();
    for (int i = 0; i < removals.size(); i += max) {
      parts.add(new SyncPlan(removals.subList(i, Math.min(i + max, removals.size())), List.of()));
    }
    for (int i = 0; i < updates.size(); i += max) {
      parts.add(new SyncPlan(List.of(), updates.subList(i, Math.min(i + max, updates.size()))));
    }
    return List.copyOf(parts);
  }

  public boolean empty() {
    return updates.isEmpty() && removals.isEmpty();
  }
}
