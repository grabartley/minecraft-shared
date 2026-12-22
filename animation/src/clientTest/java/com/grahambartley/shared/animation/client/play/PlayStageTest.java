package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlayStageTest {

  private static final int PLAYER = 7;
  private static final int OTHER = 8;
  private static final Identifier ACTION = ClipChannel.ACTION.id();
  private static final ClipPlay RISE = FakeClips.held(FakeClips.RISE);
  private static final ClipPlay SINK = FakeClips.held(FakeClips.SINK);

  private final Object world = new Object();
  private final List<Float> read = new ArrayList<>();
  private final PlayStage stage =
      new PlayStage(
          (entityId, tickDelta) -> {
            read.add(tickDelta);
            return new FakeClips(false);
          });

  @BeforeEach
  void enter() {
    stage.enter(world);
  }

  @ParameterizedTest
  @ValueSource(floats = {0.0F, 0.3F, 0.95F})
  @DisplayName("a clip that starts between two frames takes over from the last frame drawn")
  void startsFromTheLastFrame(final float drawnAt) {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    pass(2);
    final float last = shown(PLAYER, drawnAt);
    stage.start(PLAYER, SINK, 0, PlayedBy.SERVER);
    assertEquals(last, shown(PLAYER, drawnAt), 1e-3F);
  }

  @ParameterizedTest
  @ValueSource(floats = {0.0F, 0.3F, 0.95F})
  @DisplayName("a clip that stops between two frames blends out from the last frame drawn")
  void stopsFromTheLastFrame(final float drawnAt) {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    pass(6);
    final float last = shown(PLAYER, drawnAt);
    stage.stop(PLAYER, ACTION, PlayedBy.SERVER);
    assertEquals(last, shown(PLAYER, drawnAt), 1e-3F);
    pass(4);
    assertEquals(0.0F, shown(PLAYER, drawnAt), 1e-3F);
  }

  @Test
  @DisplayName("a player drawn a whole tick ahead in a screen does not move the time of the world")
  void drawnInAScreen() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    pass(6);
    final float last = shown(PLAYER, 0.25F);
    shown(PLAYER, 1.0F);
    stage.stop(PLAYER, ACTION, PlayedBy.SERVER);
    assertEquals(last, shown(PLAYER, 0.25F), 1e-3F);
  }

  @Test
  @DisplayName("a frame poses a player once, however many parts ask for the pose")
  void posedOnceAFrame() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    final ClipPose first = stage.pose(PLAYER, 0.5F);
    assertSame(first, stage.pose(PLAYER, 0.5F));
    stage.start(PLAYER, SINK, 0, PlayedBy.SERVER);
    assertEquals(0.0F, shown(PLAYER, 0.5F) - FakeClips.shown(first, "body"), 1e-3F);
  }

  @Test
  @DisplayName("the clips are read for the moment that is drawn")
  void readsForTheFrame() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    stage.pose(PLAYER, 0.75F);
    assertEquals(0.75F, read.getLast());
  }

  @Test
  @DisplayName("each player plays their own clips until they leave or finish")
  void players() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    stage.start(OTHER, SINK, 0, PlayedBy.SERVER);
    pass(4);
    assertEquals(104.0F, shown(PLAYER, 0.0F));
    assertEquals(-100.0F, shown(OTHER, 0.0F));
    stage.forget(PLAYER);
    assertSame(ClipPose.REST, stage.pose(PLAYER, 0.0F));
    stage.stop(OTHER, ACTION, PlayedBy.SERVER);
    pass(4);
    assertSame(ClipPose.REST, stage.pose(OTHER, 0.0F));
  }

  @Test
  @DisplayName("a new world starts with nothing playing")
  void newWorld() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    stage.enter(world);
    assertEquals(1, stage.playing(PLAYER, 0.0F).size());
    stage.enter(new Object());
    assertEquals(List.of(), stage.playing(PLAYER, 0.0F));
  }

  @Test
  @DisplayName("a clip with no file blends out the one it replaces and is not listed as playing")
  void missingClip() {
    stage.start(PLAYER, RISE, 0, PlayedBy.SERVER);
    pass(6);
    stage.start(PLAYER, FakeClips.held(FakeClips.MISSING), 0, PlayedBy.SERVER);
    assertEquals(List.of(), stage.playing(PLAYER, 0.0F));
    pass(4);
    assertEquals(0.0F, shown(PLAYER, 0.0F));
  }

  private void pass(final int ticks) {
    for (int tick = 0; tick < ticks; tick++) {
      stage.tick();
    }
  }

  private float shown(final int player, final float tickDelta) {
    return FakeClips.shown(stage.pose(player, tickDelta), "body");
  }
}
