package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.Crossing;
import com.grahambartley.shared.awareness.level.PairTable;
import com.grahambartley.shared.awareness.network.SyncSnapshot.Source;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SyncSnapshotTest {

  private static final Identifier GUARDS = Identifier.of("heist", "guards");
  private static final Identifier DOGS = Identifier.of("dogs", "barks");
  private static final UUID ALEX = UUID.randomUUID();
  private static final UUID SAM = UUID.randomUUID();
  private static final Watcher GUARD = new Watcher.EntityWatcher(UUID.randomUUID());
  private static final Watcher FAR_GUARD = new Watcher.EntityWatcher(UUID.randomUUID());
  private static final WatcherRef GUARD_REF = new WatcherRef.EntityRef(1);
  private static final BlockPos GUARD_EYES = new BlockPos(3, 65, -2);

  private static final SyncSnapshot.Resolver NEAR_GUARD_ONLY =
      (watcher, player) ->
          watcher.equals(GUARD)
              ? Optional.of(new SyncSnapshot.Placed(GUARD_REF, GUARD_EYES))
              : Optional.empty();

  private final PairTable<Watcher> guards = new PairTable<>(FallRule.of(40, 10.0));
  private final PairTable<Watcher> dogs = new PairTable<>(FallRule.of(40, 10.0));

  @Test
  void sendsEachPlayerTheirOwnRoundedValues() {
    guards.add(GUARD, ALEX, 30.7, 0);
    guards.add(GUARD, SAM, 0.2, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 1);
    assertEquals(
        Map.of(
            GUARD_REF,
            new WireEntry(
                GUARDS,
                GUARD_REF,
                GUARD_EYES,
                30,
                AwarenessState.SUSPICIOUS,
                Set.of(Crossing.NOTICED))),
        snapshot.get(ALEX));
    assertEquals(
        Map.of(
            GUARD_REF,
            new WireEntry(
                GUARDS,
                GUARD_REF,
                GUARD_EYES,
                1,
                AwarenessState.SUSPICIOUS,
                Set.of(Crossing.NOTICED))),
        snapshot.get(SAM));
  }

  @Test
  void aChannelWithIndicatorsOffSendsNothing() {
    guards.add(GUARD, ALEX, 50.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(new SyncSnapshot.Source(GUARDS, false, guards)), NEAR_GUARD_ONLY, 1);
    assertTrue(snapshot.isEmpty());
  }

  @Test
  void aWatcherTheResolverCannotPlaceIsLeftOut() {
    guards.add(FAR_GUARD, ALEX, 50.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 1);
    assertTrue(snapshot.isEmpty());
  }

  @Test
  void theStateIsReadAtTheGivenTick() {
    guards.add(GUARD, ALEX, 30.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(new SyncSnapshot.Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 40);
    assertEquals(AwarenessState.SEARCHING, snapshot.get(ALEX).get(GUARD_REF).state());
  }

  @Test
  void whenTwoChannelsShareAWatcherTheHigherOneIsSent() {
    guards.add(GUARD, ALEX, 30.0, 0);
    dogs.add(GUARD, ALEX, 80.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(
                new SyncSnapshot.Source(GUARDS, true, guards),
                new SyncSnapshot.Source(DOGS, true, dogs)),
            NEAR_GUARD_ONLY,
            1);
    assertEquals(
        new WireEntry(
            DOGS,
            GUARD_REF,
            GUARD_EYES,
            80,
            AwarenessState.SUSPICIOUS,
            Set.of(Crossing.NOTICED, Crossing.HALF_WAY)),
        snapshot.get(ALEX).get(GUARD_REF));
  }

  @Test
  void theHigherChannelWinsWhicheverIsReadFirst() {
    guards.add(GUARD, ALEX, 90.0, 0);
    dogs.add(GUARD, ALEX, 20.0, 0);
    final Map<UUID, Map<WatcherRef, WireEntry>> snapshot =
        SyncSnapshot.of(
            List.of(
                new SyncSnapshot.Source(GUARDS, true, guards),
                new SyncSnapshot.Source(DOGS, true, dogs)),
            NEAR_GUARD_ONLY,
            1);
    assertEquals(GUARDS, snapshot.get(ALEX).get(GUARD_REF).channel());
  }

  @Test
  void aCrossingIsSentWithTheNextSnapshotOnly() {
    guards.add(GUARD, ALEX, 30.0, 0);
    final Source source = new Source(GUARDS, true, guards);
    assertEquals(
        Set.of(Crossing.NOTICED),
        SyncSnapshot.of(List.of(source), NEAR_GUARD_ONLY, 1).get(ALEX).get(GUARD_REF).crossed());
    assertEquals(
        Set.of(),
        SyncSnapshot.of(List.of(source), NEAR_GUARD_ONLY, 2).get(ALEX).get(GUARD_REF).crossed());
  }

  @Test
  void crossingsWhileIndicatorsAreOffAreNeverSentLater() {
    guards.add(GUARD, ALEX, 100.0, 0);
    SyncSnapshot.of(List.of(new Source(GUARDS, false, guards)), NEAR_GUARD_ONLY, 1);
    assertEquals(
        Set.of(),
        SyncSnapshot.of(List.of(new Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 2)
            .get(ALEX)
            .get(GUARD_REF)
            .crossed());
  }

  @Test
  void twoChannelsOnOneWatcherSendTheCrossingsOfBoth() {
    guards.set(GUARD, ALEX, 30.0, 0);
    SyncSnapshot.of(List.of(new Source(GUARDS, true, guards)), NEAR_GUARD_ONLY, 0);
    guards.add(GUARD, ALEX, 30.0, 1);
    dogs.add(GUARD, ALEX, 5.0, 1);
    final WireEntry sent =
        SyncSnapshot.of(
                List.of(new Source(GUARDS, true, guards), new Source(DOGS, true, dogs)),
                NEAR_GUARD_ONLY,
                1)
            .get(ALEX)
            .get(GUARD_REF);
    assertEquals(GUARDS, sent.channel());
    assertEquals(60, sent.value());
    assertEquals(Set.of(Crossing.NOTICED, Crossing.HALF_WAY), sent.crossed());
  }

  @Test
  void aCrossingWhileTheWatcherCannotBePlacedIsNeverSentLater() {
    guards.add(GUARD, ALEX, 100.0, 0);
    final Source source = new Source(GUARDS, true, guards);
    SyncSnapshot.of(List.of(source), (watcher, player) -> Optional.empty(), 1);
    assertEquals(
        Set.of(),
        SyncSnapshot.of(List.of(source), NEAR_GUARD_ONLY, 2).get(ALEX).get(GUARD_REF).crossed());
  }

  @ParameterizedTest
  @CsvSource({
    "-3.0, 0",
    "0.0, 0",
    "NaN, 0",
    "0.0001, 1",
    "0.99, 1",
    "1.0, 1",
    "1.99, 1",
    "49.999, 49",
    "50.0, 50",
    "99.99, 99",
    "100.0, 100",
    "250.0, 100"
  })
  void roundsDownButKeepsAnyNoticeAtOne(final double value, final int sent) {
    assertEquals(sent, SyncSnapshot.sent(value));
  }
}
