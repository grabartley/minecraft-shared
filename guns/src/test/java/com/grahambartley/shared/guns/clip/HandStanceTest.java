package com.grahambartley.shared.guns.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunClips;
import com.grahambartley.shared.guns.data.GunSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HandStanceTest {

  private static final int DRAW_TICKS = 9;
  private static final int AIM_TICKS = 5;
  private static final Stance HIP = new Stance(false, false, false, false, false);
  private static final Stance AIMED = new Stance(false, true, false, false, false);
  private static final Stance SPRINTING = new Stance(true, false, false, false, false);
  private static final int RAISE_TICKS = 3;
  private static final GunSpec GUN =
      TestGuns.clipped(
          TestGuns.servicePistol(),
          new GunClips(
              Arrays.stream(GunClip.values())
                  .collect(Collectors.toMap(Function.identity(), HandStanceTest::clip))));

  private final List<ClipPlay> started = new ArrayList<>();
  private final List<ClipChannel> stopped = new ArrayList<>();
  private final ClipOutput output =
      new ClipOutput() {
        @Override
        public void start(final ClipPlay play) {
          started.add(play);
        }

        @Override
        public void stop(final ClipChannel channel) {
          stopped.add(channel);
        }
      };
  private final HandStance stance = new HandStance(Hand.MAIN_HAND);

  private static Clip clip(final GunClip clip) {
    return new Clip(Identifier.of("test", "pistol"), clip.asString());
  }

  private static Optional<HandStance.Held> held(final Stance how) {
    return Optional.of(new HandStance.Held(GUN, ClipHand.MAIN, DRAW_TICKS, AIM_TICKS, how));
  }

  private static ClipPlay pose(final GunClip clip) {
    return ClipPlay.held(clip(clip), GunChannels.pose(Hand.MAIN_HAND))
        .blending(RAISE_TICKS, RAISE_TICKS)
        .with(ClipHand.MAIN)
        .followingLook();
  }

  private static ClipPlay move(final GunClip clip, final int ticks) {
    return ClipPlay.once(clip(clip), GunChannels.move(Hand.MAIN_HAND))
        .with(ClipHand.MAIN)
        .lasting(ticks);
  }

  private void settle(final Stance how) {
    stance.follow(held(how), true, output);
    started.clear();
    stopped.clear();
  }

  @Test
  @DisplayName("a drawn gun is held at the hip and plays its draw over the draw time")
  void draws() {
    stance.follow(held(HIP), true, output);
    assertEquals(List.of(pose(GunClip.HIP_IDLE), move(GunClip.DRAW, DRAW_TICKS)), started);
    assertEquals(List.of(), stopped);
  }

  @Test
  @DisplayName("holding the gun the same way starts nothing again")
  void unchanged() {
    settle(HIP);
    stance.follow(held(HIP), false, output);
    assertEquals(List.of(), started);
    assertEquals(List.of(), stopped);
  }

  @Test
  @DisplayName("raising and lowering the aim each play once over the aim time")
  void aims() {
    settle(HIP);
    stance.follow(held(AIMED), false, output);
    stance.follow(held(AIMED), false, output);
    stance.follow(held(HIP), false, output);
    assertEquals(
        List.of(
            pose(GunClip.AIMED_IDLE),
            move(GunClip.AIM_IN, AIM_TICKS).followingLook(),
            pose(GunClip.HIP_IDLE),
            move(GunClip.AIM_OUT, AIM_TICKS).followingLook()),
        started);
  }

  @Test
  @DisplayName("a gun lowered for a sprint does not follow the look")
  void sprints() {
    settle(HIP);
    stance.follow(held(SPRINTING), false, output);
    assertEquals(
        List.of(
            ClipPlay.held(clip(GunClip.SPRINT), GunChannels.pose(Hand.MAIN_HAND))
                .blending(RAISE_TICKS, RAISE_TICKS)
                .with(ClipHand.MAIN)),
        started);
  }

  @Test
  @DisplayName("putting the gun away stops its pose, move and action")
  void putAway() {
    settle(AIMED);
    stance.follow(Optional.empty(), true, output);
    assertEquals(List.of(), started);
    assertEquals(
        List.of(
            GunChannels.move(Hand.MAIN_HAND),
            GunChannels.action(Hand.MAIN_HAND),
            GunChannels.pose(Hand.MAIN_HAND)),
        stopped);
    stopped.clear();
    stance.follow(Optional.empty(), false, output);
    assertEquals(List.of(), stopped);
  }

  @Test
  @DisplayName("drawing a second gun cuts what the first was doing")
  void swaps() {
    settle(AIMED);
    stance.follow(held(HIP), true, output);
    assertEquals(
        List.of(GunChannels.move(Hand.MAIN_HAND), GunChannels.action(Hand.MAIN_HAND)), stopped);
    assertEquals(List.of(pose(GunClip.HIP_IDLE), move(GunClip.DRAW, DRAW_TICKS)), started);
  }

  @Test
  @DisplayName(
      "a gun with no draw time draws at the clip's own length, and one that aims at once plays no clip for it")
  void instantMoves() {
    stance.follow(Optional.of(new HandStance.Held(GUN, ClipHand.MAIN, 0, 0, HIP)), true, output);
    stance.follow(Optional.of(new HandStance.Held(GUN, ClipHand.MAIN, 0, 0, AIMED)), false, output);
    assertEquals(
        List.of(pose(GunClip.HIP_IDLE), move(GunClip.DRAW, 0), pose(GunClip.AIMED_IDLE)), started);
  }
}
