package com.grahambartley.shared.skills.client.cue;

import com.grahambartley.shared.skills.client.api.PowerCue;
import com.grahambartley.shared.skills.client.api.PowerCues;
import com.grahambartley.shared.skills.power.PowerCuePayload;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Identifier;

public final class RunningCues {

  private final Function<Identifier, Optional<PowerCue>> cues;
  private final Map<Identifier, PowerCue> running = new HashMap<>();

  RunningCues(final Function<Identifier, Optional<PowerCue>> cues) {
    this.cues = cues;
  }

  public static void register() {
    final RunningCues client = new RunningCues(PowerCues::find);
    ClientPlayNetworking.registerGlobalReceiver(
        PowerCuePayload.ID, (payload, context) -> client.receive(payload));
    ClientTickEvents.END_CLIENT_TICK.register(
        minecraft -> {
          if (minecraft.player == null) {
            client.endAll();
          }
        });
  }

  void receive(final PowerCuePayload payload) {
    if (payload.starts()) {
      cues.apply(payload.cue()).ifPresent(cue -> start(cue, payload.skill(), payload.ticks()));
    } else {
      end(payload.skill());
    }
  }

  void endAll() {
    Map.copyOf(running).keySet().forEach(this::end);
  }

  private void start(final PowerCue cue, final Identifier skill, final int ticks) {
    running.put(skill, cue);
    cue.start(skill, ticks);
    if (ticks == 0) {
      end(skill);
    }
  }

  private void end(final Identifier skill) {
    final PowerCue cue = running.remove(skill);
    if (cue != null) {
      cue.end(skill);
    }
  }
}
