package com.grahambartley.shared.awareness.client.track;

import com.grahambartley.shared.awareness.client.look.Fade;
import com.grahambartley.shared.awareness.level.AwarenessLevel;
import com.grahambartley.shared.awareness.level.AwarenessState;
import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.awareness.network.WatcherRef;
import com.grahambartley.shared.awareness.network.WireEntry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientWatchers {

  public static final int TICK_COOLDOWN = 60;

  private final Map<WatcherRef, TrackedWatcher> tracked = new LinkedHashMap<>();
  private final Map<WatcherRef, Long> lastTick = new HashMap<>();
  private long now;

  public List<Cue> accept(final AwarenessPayload payload) {
    payload.removals().forEach(this::remove);
    final List<Cue> cues = new ArrayList<>();
    for (final WireEntry entry : payload.updates()) {
      cues.addAll(update(entry));
    }
    return cues;
  }

  public void tick() {
    now++;
    tracked.values().removeIf(watcher -> Fade.gone(watcher.removedAt(), now));
    lastTick.values().removeIf(at -> now - at >= TICK_COOLDOWN);
  }

  public void clear() {
    tracked.clear();
    lastTick.clear();
  }

  public long now() {
    return now;
  }

  public Collection<TrackedWatcher> all() {
    return Collections.unmodifiableCollection(tracked.values());
  }

  public boolean toneOn() {
    return tracked.values().stream()
        .anyMatch(
            watcher ->
                !watcher.removed()
                    && watcher.value() >= AwarenessLevel.HALF
                    && watcher.value() < AwarenessLevel.MAX);
  }

  private void remove(final WatcherRef ref) {
    final TrackedWatcher watcher = tracked.get(ref);
    if (watcher != null) {
      watcher.remove(now);
    }
  }

  private Set<Cue> update(final WireEntry entry) {
    final EnumSet<Cue> cues = EnumSet.noneOf(Cue.class);
    final TrackedWatcher watcher = tracked.get(entry.watcher());
    final boolean fresh = watcher == null || watcher.removed();
    final boolean wasAlerted = watcher != null && watcher.state() == AwarenessState.ALERTED;
    if (watcher == null) {
      tracked.put(entry.watcher(), new TrackedWatcher(entry, now));
    } else {
      watcher.accept(entry, now);
    }
    if (fresh && !lastTick.containsKey(entry.watcher())) {
      lastTick.put(entry.watcher(), now);
      cues.add(Cue.TICK);
    }
    if (entry.state() == AwarenessState.ALERTED && !wasAlerted) {
      cues.add(Cue.STING);
    }
    return cues;
  }
}
