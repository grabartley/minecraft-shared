package com.grahambartley.shared.awareness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;

class ChannelTablesTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void aRegisteredChannelsTableFallsByItsOwnRule() {
    final Identifier id = Identifier.of("tables_test", "falls");
    AwarenessChannel.builder(id, FALL).register();
    final PairTable<Watcher> table = ChannelTables.of(id);
    final UUID player = UUID.randomUUID();
    final Watcher watcher = new Watcher.BlockWatcher(World.OVERWORLD, BlockPos.ORIGIN);
    table.set(watcher, player, 50.0, 0);
    table.tick(39);
    assertEquals(50.0, table.value(watcher, player));
    table.tick(40);
    assertEquals(49.5, table.value(watcher, player), 1.0e-9);
    assertTrue(ChannelTables.all().contains(table));
  }

  @Test
  void aSecondTableForOneChannelFails() {
    final Identifier id = Identifier.of("tables_test", "twice");
    final PairTable<Watcher> first = new PairTable<>(FALL);
    ChannelTables.add(id, first);
    assertThrows(IllegalStateException.class, () -> ChannelTables.add(id, new PairTable<>(FALL)));
    assertSame(first, ChannelTables.of(id));
  }

  @Test
  void anUnknownChannelHasNoTable() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ChannelTables.of(Identifier.of("tables_test", "unknown")));
  }
}
