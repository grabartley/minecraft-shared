package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.FallRule;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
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
    assertEquals(Optional.of(glass), channel.seeThrough());
    assertFalse(channel.indicatorsOn(null));
  }

  @Test
  void itsPairsFallByItsOwnRule() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "falls"), FALL).register();
    final UUID player = UUID.randomUUID();
    final Watcher watcher = new Watcher.BlockWatcher(World.OVERWORLD, BlockPos.ORIGIN);
    channel.table().set(watcher, player, 50.0, 0);
    channel.table().tick(39);
    assertEquals(50.0, channel.table().value(watcher, player));
    channel.table().tick(40);
    assertEquals(49.5, channel.table().value(watcher, player), 1.0e-9);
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
