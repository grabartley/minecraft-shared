package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.FallRule;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class AwarenessChannelTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void keepsWhatItWasBuiltWith() {
    final TagKey<Block> glass =
        TagKey.of(RegistryKeys.BLOCK, Identifier.of("heist", "see_through"));
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "built"), FALL)
            .seeThrough(glass)
            .indicators(server -> false)
            .register();
    assertEquals(Identifier.of("channel_test", "built"), channel.id());
    assertSame(FALL, channel.fall());
    assertEquals(Optional.of(glass), channel.seeThrough());
    assertFalse(channel.indicatorsOn(null));
    assertSame(FALL, channel.table().fall());
  }

  @Test
  void byDefaultEveryBlockStopsSightAndIndicatorsAreOn() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "defaults"), FALL).register();
    assertEquals(Optional.empty(), channel.seeThrough());
    assertTrue(channel.indicatorsOn(null));
  }

  @Test
  void refusesMissingParts() {
    assertThrows(NullPointerException.class, () -> AwarenessChannel.builder(null, FALL));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "x"), null));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "y"), FALL).indicators(null));
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "z"), FALL).seeThrough(null));
  }
}
