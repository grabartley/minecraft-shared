package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.Power;
import com.grahambartley.shared.skills.api.PowerHeading;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

final class Casts {

  record Cast(
      Identifier skill,
      Power power,
      PowerHeading heading,
      List<Optional<Object>> choices,
      long doneAt) {}

  private static final AttachmentType<Cast> TYPE =
      AttachmentRegistry.create(SkillsModule.id("power_cast"));

  private Casts() {}

  static void register() {}

  static boolean isCasting(final ServerPlayerEntity player) {
    return player.hasAttached(TYPE);
  }

  static void start(final ServerPlayerEntity player, final Cast cast) {
    player.setAttached(TYPE, cast);
    PowerSigns.show(player, cast.power());
  }

  static Optional<Cast> takeDone(final ServerPlayerEntity player) {
    final Cast cast = player.getAttached(TYPE);
    if (cast == null || player.getWorld().getTime() < cast.doneAt()) {
      return Optional.empty();
    }
    player.removeAttached(TYPE);
    return Optional.of(cast);
  }

  static boolean stop(final ServerPlayerEntity player) {
    final Cast cast = player.removeAttached(TYPE);
    if (cast == null) {
      return false;
    }
    PowerSigns.stopClip(player, cast.power());
    return true;
  }
}
