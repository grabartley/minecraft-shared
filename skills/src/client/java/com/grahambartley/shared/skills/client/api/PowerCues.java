package com.grahambartley.shared.skills.client.api;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Identifier;

public final class PowerCues {

  private static final Map<Identifier, PowerCue> CUES = new ConcurrentHashMap<>();

  private PowerCues() {}

  public static void register(final Identifier id, final PowerCue cue) {
    if (CUES.putIfAbsent(id, Objects.requireNonNull(cue, "cue")) != null) {
      throw new IllegalStateException("Power cue " + id + " is already registered");
    }
  }

  public static Optional<PowerCue> find(final Identifier id) {
    return Optional.ofNullable(CUES.get(id));
  }
}
