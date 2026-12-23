package com.grahambartley.shared.skills.client.cue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.client.api.PowerCue;
import com.grahambartley.shared.skills.power.PowerCuePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RunningCuesTest {

  private static final Identifier CUE = Identifier.of("test", "cue");
  private static final Identifier SKILL = Identifier.of("test", "skill");

  private final List<String> heard = new ArrayList<>();
  private final RunningCues cues =
      new RunningCues(id -> Optional.ofNullable(Map.of(CUE, recording()).get(id)));

  @Test
  @DisplayName("the cue of a plain power starts and ends at once")
  void plain() {
    cues.receive(new PowerCuePayload(CUE, SKILL, true, 0));
    assertEquals(List.of("start 0", "end"), heard);
  }

  @Test
  @DisplayName("the cue of a lasting power ends once, however often its time changes")
  void lasting() {
    cues.receive(new PowerCuePayload(CUE, SKILL, true, 40));
    cues.receive(new PowerCuePayload(CUE, SKILL, true, 80));
    cues.receive(new PowerCuePayload(CUE, SKILL, false, 0));
    cues.receive(new PowerCuePayload(CUE, SKILL, false, 0));
    assertEquals(List.of("start 40", "start 80", "end"), heard);
  }

  @Test
  @DisplayName("leaving ends every running cue")
  void leaving() {
    cues.receive(new PowerCuePayload(CUE, SKILL, true, 40));
    cues.endAll();
    cues.endAll();
    assertEquals(List.of("start 40", "end"), heard);
  }

  @Test
  @DisplayName("a cue nobody registered is ignored")
  void unknown() {
    cues.receive(new PowerCuePayload(SKILL, SKILL, true, 40));
    cues.receive(new PowerCuePayload(SKILL, SKILL, false, 0));
    assertEquals(List.of(), heard);
  }

  private PowerCue recording() {
    return new PowerCue() {
      @Override
      public void start(final Identifier skill, final int ticks) {
        heard.add("start " + ticks);
      }

      @Override
      public void end(final Identifier skill) {
        heard.add("end");
      }
    };
  }
}
