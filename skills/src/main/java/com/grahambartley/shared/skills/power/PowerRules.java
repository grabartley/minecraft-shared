package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.api.PowerAim;
import com.grahambartley.shared.skills.api.PowerRefusal;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.server.network.ServerPlayerEntity;

final class PowerRules {

  private PowerRules() {}

  static Optional<PowerRefusal> ableToAct(final ServerPlayerEntity player) {
    if (player.isSpectator()) {
      return Optional.of(PowerRefusal.SPECTATOR);
    }
    return player.isAlive() ? Optional.empty() : Optional.of(PowerRefusal.DEAD);
  }

  static Optional<PowerRefusal> first(final Stream<Supplier<Optional<PowerRefusal>>> checks) {
    return checks.map(Supplier::get).flatMap(Optional::stream).findFirst();
  }

  static Optional<PowerRefusal> refusal(final List<PowerAim> aims) {
    return aims.stream().map(PowerAim::refusal).flatMap(Optional::stream).findFirst();
  }
}
