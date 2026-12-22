package com.grahambartley.shared.awareness.api;

import com.grahambartley.shared.awareness.level.Crossing;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class AwarenessEvents {

  public static final Event<Crossed> NOTICED = event();
  public static final Event<Crossed> HALF_WAY = event();
  public static final Event<Crossed> ALERTED = event();
  public static final Event<Removed> WATCHER_REMOVED =
      EventFactory.createArrayBacked(
          Removed.class,
          listeners ->
              watcher -> {
                for (final Removed listener : listeners) {
                  listener.onRemoved(watcher);
                }
              });

  private AwarenessEvents() {}

  static Event<Crossed> of(final Crossing crossing) {
    return switch (crossing) {
      case NOTICED -> NOTICED;
      case HALF_WAY -> HALF_WAY;
      case ALERTED -> ALERTED;
    };
  }

  private static Event<Crossed> event() {
    return EventFactory.createArrayBacked(
        Crossed.class,
        listeners ->
            (channel, watcher, player) -> {
              for (final Crossed listener : listeners) {
                listener.onCrossed(channel, watcher, player);
              }
            });
  }

  @FunctionalInterface
  public interface Removed {
    void onRemoved(Watcher watcher);
  }

  @FunctionalInterface
  public interface Crossed {
    void onCrossed(AwarenessChannel channel, Watcher watcher, ServerPlayerEntity player);
  }
}
