package com.grahambartley.shared.grapple.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class GrappleEvents {

  public static final Event<Ended> ENDED =
      EventFactory.createArrayBacked(
          Ended.class,
          listeners ->
              (player, pull, ending) -> {
                for (final Ended listener : listeners) {
                  listener.onEnded(player, pull, ending);
                }
              });

  private GrappleEvents() {}

  @FunctionalInterface
  public interface Ended {
    void onEnded(ServerPlayerEntity player, GrapplePull pull, GrappleEnding ending);
  }
}
