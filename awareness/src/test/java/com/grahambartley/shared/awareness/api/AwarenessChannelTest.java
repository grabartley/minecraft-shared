package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.ChannelTables;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class AwarenessChannelTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void registerPutsATableWithItsFallRuleInChannelTables() {
    final Identifier id = Identifier.of("channel_test", "falls");
    AwarenessChannel.builder(id, FALL).register();
    final PairTable<Watcher> table = ChannelTables.of(id);
    final UUID player = UUID.randomUUID();
    final Watcher watcher = new Watcher.BlockWatcher(World.OVERWORLD, BlockPos.ORIGIN);
    table.set(watcher, player, 50.0, 0);
    table.tick(39);
    assertEquals(50.0, table.value(watcher, player));
    table.tick(40);
    assertEquals(49.5, table.value(watcher, player), 1.0e-9);
  }

  @Test
  void keepsWhatItWasBuiltWith() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "built"), FALL)
            .indicators(server -> false)
            .register();
    assertEquals(Identifier.of("channel_test", "built"), channel.id());
    assertFalse(channel.indicatorsOn(null));
  }

  @Test
  void byDefaultIndicatorsAreOn() {
    final AwarenessChannel channel =
        AwarenessChannel.builder(Identifier.of("channel_test", "defaults"), FALL).register();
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
    assertThrows(
        NullPointerException.class,
        () -> AwarenessChannel.builder(Identifier.of("channel_test", "w"), FALL).blocksSight(null));
  }
}
