package com.grahambartley.shared.awareness.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SyncPlan(List<WireEntry> updates, List<WatcherRef> removals) {

  public static SyncPlan between(
      final Map<WatcherRef, WireEntry> sent, final Map<WatcherRef, WireEntry> now) {
    final List<WireEntry> updates = new ArrayList<>();
    final List<WatcherRef> removals = new ArrayList<>();
    sent.keySet().stream().filter(ref -> !now.containsKey(ref)).forEach(removals::add);
    now.forEach(
        (ref, entry) -> {
          if (!entry.equals(sent.get(ref))) {
            updates.add(entry);
          }
        });
    return new SyncPlan(List.copyOf(updates), List.copyOf(removals));
  }

  public static SyncPlan removeAll(final Map<WatcherRef, WireEntry> sent) {
    return new SyncPlan(List.of(), List.copyOf(sent.keySet()));
  }

  public SyncPlan then(final SyncPlan next) {
    final List<WatcherRef> allRemovals = new ArrayList<>(removals);
    allRemovals.addAll(next.removals);
    final List<WireEntry> allUpdates = new ArrayList<>(updates);
    allUpdates.addAll(next.updates);
    return new SyncPlan(List.copyOf(allUpdates), List.copyOf(allRemovals));
  }

  public boolean empty() {
    return updates.isEmpty() && removals.isEmpty();
  }
}
