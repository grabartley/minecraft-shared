package com.grahambartley.shared.journal.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class JournalEvents {

  @FunctionalInterface
  public interface Progress {
    void progress(ServerPlayerEntity player, Journal journal, int openShare);
  }

  public static final Event<Progress> PROGRESS =
      EventFactory.createArrayBacked(
          Progress.class,
          listeners ->
              (player, journal, openShare) -> {
                for (final Progress listener : listeners) {
                  listener.progress(player, journal, openShare);
                }
              });

  private JournalEvents() {}
}
