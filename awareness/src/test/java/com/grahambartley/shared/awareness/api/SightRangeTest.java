package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SightRangeTest {

  @ParameterizedTest
  @CsvSource({
    "16, false, false, false, 16",
    "12, false, false, false, 12",
    "16, true, false, false, 8",
    "12, true, false, false, 8",
    "16, false, true, false, 3",
    "16, true, true, false, 3",
    "16, true, true, true, 16",
    "12, false, false, true, 16",
    "6, true, false, false, 6"
  })
  void theShortestRangeCountsUnlessThePlayerGlows(
      final double base,
      final boolean sneaking,
      final boolean invisible,
      final boolean glowing,
      final double range) {
    assertEquals(range, SightRange.of(base, sneaking, invisible, glowing));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "a sneaking player, true, false, false, 8",
    "an invisible player, false, true, false, 3",
    "a glowing player, true, true, true, 16",
    "a player doing none of them, false, false, false, 12"
  })
  void theRangeFollowsWhatThePlayerIsDoing(
      final String shows,
      final boolean sneaking,
      final boolean invisible,
      final boolean glowing,
      final double range) {
    final PlayerEntity player = mock(PlayerEntity.class);
    when(player.isSneaking()).thenReturn(sneaking);
    when(player.hasStatusEffect(StatusEffects.INVISIBILITY)).thenReturn(invisible);
    when(player.hasStatusEffect(StatusEffects.GLOWING)).thenReturn(glowing);
    assertEquals(range, SightRange.of(SightRange.NIGHT, player));
  }

  @ParameterizedTest
  @CsvSource({
    "12999, false",
    "13000, true",
    "18000, true",
    "23000, true",
    "23001, false",
    "0, false",
    "37000, true",
    "-6000, true"
  })
  void nightRunsFromThirteenThousandToTwentyThreeThousand(final long time, final boolean night) {
    assertEquals(night, SightRange.night(time));
  }
}
