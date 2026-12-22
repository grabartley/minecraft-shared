package com.grahambartley.shared.animation.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActivePlaysTest {

  private static final Clip WAVE = new Clip(Identifier.of("test", "player"), "wave");
  private static final Identifier ACTION = ClipChannel.ACTION.id();

  private final ActivePlays plays = new ActivePlays();

  @Test
  @DisplayName("holding the clip that is already held sends nothing new")
  void heldAgain() {
    final ClipPlay held = ClipPlay.held(WAVE, ClipChannel.ACTION);
    assertTrue(plays.start(active(held, 0)));
    assertFalse(plays.start(active(held, 50)));
    assertEquals(50, plays.on(ACTION, 50).orElseThrow().elapsed(50));
  }

  @Test
  @DisplayName("a clip that plays once starts over each time")
  void onceAgain() {
    final ClipPlay once = ClipPlay.once(WAVE, ClipChannel.ACTION);
    assertTrue(plays.start(active(once, 0)));
    assertTrue(plays.start(active(once, 5)));
    assertEquals(2, plays.on(ACTION, 7).orElseThrow().elapsed(7));
  }

  @Test
  @DisplayName("a clip held for others is sent again when it is held for everyone")
  void audienceChange() {
    final ClipPlay held = ClipPlay.held(WAVE, ClipChannel.ACTION);
    plays.start(new ActivePlays.Active(held, 0, true));
    assertTrue(plays.start(new ActivePlays.Active(held, 0, false)));
  }

  @Test
  @DisplayName("a clip with a known length ends once it has blended out")
  void expiry() {
    final ClipPlay play =
        ClipPlay.once(WAVE, ClipChannel.ACTION).blending(2, 4).lasting(10).afterBlend();
    plays.start(active(play, 100));
    assertEquals(1, plays.all(115).size());
    assertEquals(Optional.empty(), plays.on(ACTION, 116));
    assertEquals(List.of(), plays.all(116));
  }

  @Test
  @DisplayName("a held clip with a set length goes on until it is stopped")
  void heldWithLength() {
    plays.start(active(ClipPlay.held(WAVE, ClipChannel.ACTION).lasting(10), 0));
    assertEquals(1, plays.all(1000).size());
    assertTrue(plays.stop(ACTION).isPresent());
    assertTrue(plays.stop(ACTION).isEmpty());
    assertEquals(List.of(), plays.all(1000));
  }

  @Test
  @DisplayName("each channel plays its own clip")
  void channels() {
    plays.start(active(ClipPlay.held(WAVE, ClipChannel.POSE), 0));
    plays.start(active(ClipPlay.once(WAVE, ClipChannel.ACTION), 0));
    plays.stop(ACTION);
    assertTrue(plays.on(ClipChannel.POSE.id(), 5).isPresent());
  }

  private static ActivePlays.Active active(final ClipPlay play, final long at) {
    return new ActivePlays.Active(play, at, false);
  }
}
