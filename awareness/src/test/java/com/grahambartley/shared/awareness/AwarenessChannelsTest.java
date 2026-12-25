package com.grahambartley.shared.awareness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessChannel;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.PairTable;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class AwarenessChannelsTest {

  @Test
  void findsARegisteredChannelById() {
    final Identifier id = Identifier.of("channels_test", "found");
    final AwarenessChannel channel = AwarenessChannel.builder(id, FallRule.of(40, 10.0)).register();
    assertSame(channel, AwarenessChannels.byId(id).orElseThrow());
    assertTrue(AwarenessChannels.all().contains(channel));
  }

  @Test
  void refusesASecondChannelWithTheSameId() {
    final Identifier id = Identifier.of("channels_test", "twice");
    AwarenessChannel.builder(id, FallRule.of(40, 10.0)).register();
    assertThrows(
        IllegalStateException.class,
        () -> AwarenessChannel.builder(id, FallRule.of(20, 5.0)).register());
  }

  @Test
  void anUnknownIdFindsNothing() {
    assertEquals(
        java.util.Optional.empty(),
        AwarenessChannels.byId(Identifier.of("channels_test", "missing")));
  }

  @Test
  void theListCannotBeChanged() {
    assertThrows(UnsupportedOperationException.class, () -> AwarenessChannels.all().clear());
  }

  @Test
  void keepsTheFirstTableOfAChannelRegisteredTwice() {
    final Identifier id = Identifier.of("channels_test", "table");
    final AwarenessChannel channel = AwarenessChannel.builder(id, FallRule.of(40, 10.0)).register();
    final PairTable<Watcher> first = AwarenessChannels.table(id);
    assertThrows(
        IllegalStateException.class,
        () -> AwarenessChannels.register(channel, new PairTable<Watcher>(FallRule.of(40, 10.0))));
    assertSame(first, AwarenessChannels.table(id));
    assertTrue(AwarenessChannels.tables().contains(first));
  }

  @Test
  void anUnknownChannelHasNoTable() {
    assertThrows(
        IllegalArgumentException.class,
        () -> AwarenessChannels.table(Identifier.of("channels_test", "unknown")));
  }
}
