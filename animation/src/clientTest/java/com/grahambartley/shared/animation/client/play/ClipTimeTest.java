package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.animation.api.ClipPlay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ClipTimeTest {

  @ParameterizedTest
  @CsvSource({"0, 0", "4, 4", "10, 10", "25, 10"})
  @DisplayName("a clip that plays once rests on its last frame")
  void once(final float elapsed, final float into) {
    final ClipTime time = new ClipTime(FakeClips.once(FakeClips.RISE), 10.0F, true);
    assertEquals(into, time.into(elapsed));
    assertEquals(10.0F, time.end());
  }

  @ParameterizedTest
  @CsvSource({"true, 13, 3", "true, 10, 0", "false, 13, 10"})
  @DisplayName("a held clip loops only when its file says so, and never ends")
  void held(final boolean loops, final float elapsed, final float into) {
    final ClipTime time = new ClipTime(FakeClips.held(FakeClips.RISE), 10.0F, loops);
    assertEquals(into, time.into(elapsed));
    assertEquals(Float.POSITIVE_INFINITY, time.end());
  }

  @ParameterizedTest
  @CsvSource({"0, 0", "15, 5", "30, 10"})
  @DisplayName("a clip given a length plays slower or faster to fill it")
  void stretched(final float elapsed, final float into) {
    final ClipTime time = new ClipTime(FakeClips.once(FakeClips.RISE).lasting(30), 10.0F, false);
    assertEquals(into, time.into(elapsed), 1e-5F);
    assertEquals(30.0F, time.end());
  }

  @ParameterizedTest
  @CsvSource({"0, 0", "4, 0", "6, 2", "14, 10"})
  @DisplayName("a clip that waits for its blend holds its first frame until it is in")
  void waits(final float elapsed, final float into) {
    final ClipTime time = new ClipTime(FakeClips.once(FakeClips.RISE).afterBlend(), 10.0F, false);
    assertEquals(into, time.into(elapsed));
    assertEquals(14.0F, time.end());
  }

  @Test
  @DisplayName("a clip with no length stays on its first frame")
  void still() {
    final ClipPlay play = FakeClips.held(FakeClips.RISE);
    assertEquals(0.0F, new ClipTime(play, 0.0F, true).into(7.0F));
  }
}
