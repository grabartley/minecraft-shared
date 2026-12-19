package com.grahambartley.shared.awareness;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.FallRule;
import com.grahambartley.shared.awareness.level.PairTable;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class ChannelTablesTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void aSecondTableForOneChannelFails() {
    final Identifier id = Identifier.of("tables_test", "twice");
    final PairTable<Watcher> first = new PairTable<>(FALL);
    ChannelTables.add(id, first);
    assertThrows(IllegalStateException.class, () -> ChannelTables.add(id, new PairTable<>(FALL)));
    assertSame(first, ChannelTables.of(id));
  }

  @Test
  void allHoldsWhatWasAdded() {
    final PairTable<Watcher> table = new PairTable<>(FALL);
    ChannelTables.add(Identifier.of("tables_test", "listed"), table);
    assertTrue(ChannelTables.all().contains(table));
  }

  @Test
  void anUnknownChannelHasNoTable() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ChannelTables.of(Identifier.of("tables_test", "unknown")));
  }
}
