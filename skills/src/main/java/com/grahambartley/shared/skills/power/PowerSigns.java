package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.skills.api.Power;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

final class PowerSigns {

  private PowerSigns() {}

  static void register() {
    PayloadTypeRegistry.playS2C().register(PowerCuePayload.ID, PowerCuePayload.CODEC);
  }

  static void show(final ServerPlayerEntity player, final Power power) {
    power
        .clip()
        .ifPresent(
            clip ->
                PlayerClips.start(
                    player, ClipPlay.once(clip, ClipChannel.ACTION).lasting(power.castTicks())));
    power.sound().ifPresent(sound -> sound.play(player));
  }

  static void stopClip(final ServerPlayerEntity player, final Power power) {
    if (PlayerClips.playing(player, ClipChannel.ACTION)
        .filter(play -> power.clip().filter(play.clip()::equals).isPresent())
        .isPresent()) {
      PlayerClips.stop(player, ClipChannel.ACTION);
    }
  }

  static void startCue(
      final ServerPlayerEntity player, final Identifier skill, final Power power, final int ticks) {
    cue(player, skill, power, true, ticks);
  }

  static void endCue(final ServerPlayerEntity player, final Identifier skill, final Power power) {
    cue(player, skill, power, false, 0);
  }

  private static void cue(
      final ServerPlayerEntity player,
      final Identifier skill,
      final Power power,
      final boolean starts,
      final int ticks) {
    if (power.cue().isPresent() && ServerPlayNetworking.canSend(player, PowerCuePayload.ID)) {
      ServerPlayNetworking.send(
          player, new PowerCuePayload(power.cue().get(), skill, starts, ticks));
    }
  }
}
