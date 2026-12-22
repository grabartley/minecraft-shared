package com.grahambartley.shared.animation.sync;

import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

final class ActivePlays {

  record Active(ClipPlay play, long startedAt, boolean shownToOthersOnly) {

    int elapsed(final long now) {
      return (int) Math.max(0L, now - startedAt);
    }

    private boolean over(final long now) {
      final int lead = play.has(ClipOption.WAITS_FOR_BLEND) ? play.blendIn() : 0;
      return !play.held()
          && play.ticks() > 0
          && elapsed(now) >= lead + play.ticks() + play.blendOut();
    }
  }

  private final Map<Identifier, Active> channels = new HashMap<>();

  boolean start(final Active next) {
    final Identifier channel = next.play().channel().id();
    final Active before = channels.get(channel);
    if (before != null
        && next.play().held()
        && before.play().equals(next.play())
        && before.shownToOthersOnly() == next.shownToOthersOnly()) {
      return false;
    }
    channels.put(channel, next);
    return true;
  }

  Optional<Active> stop(final Identifier channel) {
    return Optional.ofNullable(channels.remove(channel));
  }

  Optional<Active> on(final Identifier channel, final long now) {
    return Optional.ofNullable(channels.get(channel)).filter(active -> !active.over(now));
  }

  List<Active> all(final long now) {
    channels.values().removeIf(active -> active.over(now));
    return List.copyOf(channels.values());
  }
}
