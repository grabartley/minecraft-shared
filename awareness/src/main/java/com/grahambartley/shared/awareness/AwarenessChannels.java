package com.grahambartley.shared.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class AwarenessChannels {

  private static final Map<Identifier, AwarenessChannel> CHANNELS = new LinkedHashMap<>();

  private AwarenessChannels() {}

  public static synchronized AwarenessChannel register(final AwarenessChannel channel) {
    final AwarenessChannel existing = CHANNELS.putIfAbsent(channel.id(), channel);
    if (existing != null) {
      throw new IllegalStateException(
          "Awareness channel " + channel.id() + " is already registered");
    }
    return channel;
  }

  public static synchronized Optional<AwarenessChannel> byId(final Identifier id) {
    return Optional.ofNullable(CHANNELS.get(id));
  }

  public static synchronized List<AwarenessChannel> all() {
    return List.copyOf(CHANNELS.values());
  }
}
