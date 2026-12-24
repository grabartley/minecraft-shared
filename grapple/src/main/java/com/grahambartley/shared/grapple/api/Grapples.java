package com.grahambartley.shared.grapple.api;

import com.grahambartley.shared.grapple.server.FallGuard;
import com.grahambartley.shared.grapple.server.ServerPulls;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class Grapples {

  private Grapples() {}

  public static boolean start(final ServerPlayerEntity player, final GrapplePull pull) {
    return ServerPulls.start(player, pull);
  }

  public static Optional<GrapplePull> current(final ServerPlayerEntity player) {
    return ServerPulls.current(player);
  }

  public static boolean stop(final ServerPlayerEntity player, final Identifier id) {
    return ServerPulls.stop(player, id);
  }

  public static void spareNextLanding(final ServerPlayerEntity player) {
    FallGuard.spare(player);
  }
}
