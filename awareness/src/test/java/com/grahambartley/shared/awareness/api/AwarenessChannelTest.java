package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.awareness.AwarenessChannels;
import com.grahambartley.shared.awareness.level.PairTable;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class AwarenessChannelTest {

  private static final FallRule FALL = FallRule.of(40, 10.0);

  @Test
  void registerPutsATableWithItsFallRuleInAwarenessChannels() {
    final Identifier id = Identifier.of("channel_test", "falls");
    AwarenessChannel.builder(id, FALL).register();
    final PairTable<Watcher> table = AwarenessChannels.table(id);
    final UUID player = UUID.randomUUID();
    final Watcher watcher = new Watcher.BlockWatcher(World.OVERWORLD, BlockPos.ORIGIN);
    table.set(watcher, player, 50.0, 0);
    table.tick(39);
    assertEquals(50.0, table.value(watcher, player));
    table.tick(40);
    assertEquals(49.5, table.value(watcher, player), 1.0e-9);
  }

  @Test
  void highestReadsAGroupOfEntitiesAndBlocksForThatPlayerOnly() {
    final Identifier id = Identifier.of("channel_test", "highest");
    final AwarenessChannel channel = AwarenessChannel.builder(id, FALL).register();
    final PairTable<Watcher> table = AwarenessChannels.table(id);
    final UUID alex = UUID.randomUUID();
    final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
    when(player.getUuid()).thenReturn(alex);
    final Watcher guard = new Watcher.EntityWatcher(UUID.randomUUID());
    final Watcher villager = new Watcher.EntityWatcher(UUID.randomUUID());
    final Watcher eye = new Watcher.BlockWatcher(World.OVERWORLD, BlockPos.ORIGIN);
    table.set(guard, alex, 20.0, 0);
    table.set(villager, alex, 70.0, 0);
    table.set(eye, alex, 45.0, 0);
    table.set(guard, UUID.randomUUID(), 90.0, 0);
    assertEquals(70.0, channel.highest(List.of(guard, villager, eye), player));
    assertEquals(45.0, channel.highest(List.of(guard, eye), player));
  }

  @Test
  void indicatorsAreOnUnlessTheChannelTurnsThemOff() {
    final AwarenessChannel untouched =
        AwarenessChannel.builder(Identifier.of("channel_test", "defaults"), FALL).register();
    final AwarenessChannel turnedOff =
        AwarenessChannel.builder(Identifier.of("channel_test", "turned_off"), FALL)
            .indicators(server -> false)
            .register();
    assertTrue(untouched.indicatorsOn(null));
    assertFalse(turnedOff.indicatorsOn(null));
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
