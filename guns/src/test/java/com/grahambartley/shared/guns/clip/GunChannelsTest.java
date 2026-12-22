package com.grahambartley.shared.guns.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.ClipChannel;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GunChannelsTest {

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("an action shows over a move, and a move over a pose")
  void order(final Hand hand) {
    assertTrue(GunChannels.pose(hand).priority() < GunChannels.move(hand).priority());
    assertTrue(GunChannels.move(hand).priority() < GunChannels.action(hand).priority());
  }

  @Test
  @DisplayName("the two hands share no channel")
  void apart() {
    assertEquals(
        6,
        Arrays.stream(Hand.values())
            .flatMap(
                hand ->
                    Stream.of(
                        GunChannels.pose(hand), GunChannels.move(hand), GunChannels.action(hand)))
            .map(ClipChannel::id)
            .collect(Collectors.toSet())
            .size());
  }
}
