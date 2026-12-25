package com.grahambartley.shared.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class AwarenessChannels {

  private record Registered(AwarenessChannel channel, PairTable<Watcher> table) {}

  private static final Map<Identifier, Registered> CHANNELS = new LinkedHashMap<>();

  private AwarenessChannels() {}

  public static synchronized AwarenessChannel register(
      final AwarenessChannel channel, final PairTable<Watcher> table) {
    if (CHANNELS.putIfAbsent(channel.id(), new Registered(channel, table)) != null) {
      throw new IllegalStateException(
          "Awareness channel " + channel.id() + " is already registered");
    }
    return channel;
  }

  public static synchronized Optional<AwarenessChannel> byId(final Identifier id) {
    return Optional.ofNullable(CHANNELS.get(id)).map(Registered::channel);
  }

  public static synchronized List<AwarenessChannel> all() {
    return CHANNELS.values().stream().map(Registered::channel).toList();
  }

  public static synchronized PairTable<Watcher> table(final Identifier id) {
    final Registered registered = CHANNELS.get(id);
    if (registered == null) {
      throw new IllegalArgumentException("No awareness channel " + id);
    }
    return registered.table();
  }

  public static synchronized List<PairTable<Watcher>> tables() {
    return CHANNELS.values().stream().map(Registered::table).toList();
  }
}
