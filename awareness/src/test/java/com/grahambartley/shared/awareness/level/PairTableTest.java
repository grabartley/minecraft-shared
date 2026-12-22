package com.grahambartley.shared.awareness.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.api.AwarenessState;
import com.grahambartley.shared.awareness.api.FallRule;
import com.grahambartley.shared.awareness.api.LastSighting;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class PairTableTest {

  private static final UUID ALEX = UUID.randomUUID();
  private static final UUID SAM = UUID.randomUUID();

  private final PairTable<String> table = new PairTable<>(FallRule.of(40, 10.0));

  @Test
  void eachWatcherAndPlayerPairHasItsOwnValue() {
    table.add("guard", ALEX, 30.0, 0);
    table.add("guard", SAM, 10.0, 0);
    table.add("eye", ALEX, 70.0, 0);
    assertEquals(30.0, table.value("guard", ALEX));
    assertEquals(10.0, table.value("guard", SAM));
    assertEquals(70.0, table.value("eye", ALEX));
    assertEquals(0.0, table.value("eye", SAM));
  }

  @Test
  void anUnknownPairIsCalm() {
    assertEquals(AwarenessState.CALM, table.state("nobody", ALEX, 0));
    assertFalse(table.held("nobody", ALEX, 0));
  }

  @Test
  void highestReadsTheTopValueOfAGroup() {
    table.add("guard", ALEX, 30.0, 0);
    table.add("eye", ALEX, 70.0, 0);
    table.add("villager", SAM, 90.0, 0);
    assertEquals(70.0, table.highest(List.of("guard", "eye", "villager"), ALEX));
    assertEquals(30.0, table.highest(List.of("guard"), ALEX));
    assertEquals(0.0, table.highest(List.of(), ALEX));
    assertEquals(0.0, table.highest(List.of("missing"), ALEX));
  }

  @Test
  void tickFallsEveryPairAndDropsCalmOnes() {
    table.add("guard", ALEX, 1.0, 0);
    table.add("eye", ALEX, 50.0, 0);
    for (long tick = 1; tick <= 42; tick++) {
      table.tick(tick);
    }
    assertEquals(0.0, table.value("guard", ALEX));
    assertEquals(48.5, table.value("eye", ALEX), 1.0e-9);
    assertEquals(1, pairs());
  }

  @Test
  void settingZeroRemovesThePair() {
    table.add("guard", ALEX, 10.0, 0);
    table.set("guard", ALEX, 0.0, 1);
    assertEquals(0, pairs());
  }

  @Test
  void holdAndReleaseReachTheRightPair() {
    table.hold("guard", ALEX, 100, 0);
    assertTrue(table.held("guard", ALEX, 50));
    assertEquals(AwarenessState.ALERTED, table.state("guard", ALEX, 50));
    table.release("guard", ALEX);
    assertFalse(table.held("guard", ALEX, 50));
    table.holdUntilReleased("eye", SAM, 0);
    assertTrue(table.held("eye", SAM, 1_000_000));
  }

  @Test
  void releasingAnUnknownPairDoesNothing() {
    table.release("guard", ALEX);
    assertEquals(0, pairs());
  }

  @Test
  void clearingAWatcherDropsEveryPlayer() {
    table.add("guard", ALEX, 10.0, 0);
    table.add("guard", SAM, 10.0, 0);
    table.add("eye", ALEX, 10.0, 0);
    table.clear("guard");
    assertEquals(0.0, table.value("guard", SAM));
    assertEquals(10.0, table.value("eye", ALEX));
  }

  @Test
  void clearingOnePairKeepsTheOthers() {
    table.add("guard", ALEX, 10.0, 0);
    table.add("guard", SAM, 20.0, 0);
    table.clear("guard", ALEX);
    table.clear("missing", ALEX);
    assertEquals(0.0, table.value("guard", ALEX));
    assertEquals(20.0, table.value("guard", SAM));
    table.clear("guard", SAM);
    assertEquals(0, pairs());
  }

  @Test
  void clearingAPlayerDropsThemFromEveryWatcher() {
    table.add("guard", ALEX, 10.0, 0);
    table.add("eye", ALEX, 10.0, 0);
    table.add("eye", SAM, 10.0, 0);
    table.clearPlayer(ALEX);
    assertEquals(1, pairs());
    assertEquals(10.0, table.value("eye", SAM));
  }

  @Test
  void clearAllEmptiesTheTable() {
    table.add("guard", ALEX, 10.0, 0);
    table.clearAll();
    assertEquals(0, pairs());
  }

  @Test
  void changesReportTheirCrossings() {
    assertEquals(Set.of(Crossing.NOTICED), table.add("guard", ALEX, 10.0, 0));
    assertEquals(Set.of(Crossing.HALF_WAY), table.set("guard", ALEX, 60.0, 1));
    assertEquals(Set.of(Crossing.ALERTED), table.hold("guard", ALEX, 20, 2));
  }

  @Test
  void forEachVisitsEveryPairWithItsState() {
    table.add("guard", ALEX, 10.0, 0);
    table.hold("eye", SAM, 100, 0);
    final List<String> seen = new ArrayList<>();
    table.forEachTakingCrossings(
        (watcher, player, value, state, crossed) ->
            seen.add(
                watcher + ":" + (player.equals(ALEX) ? "alex" : "sam") + ":" + value + ":" + state),
        1);
    assertEquals(2, seen.size());
    assertTrue(seen.contains("guard:alex:10.0:SUSPICIOUS"));
    assertTrue(seen.contains("eye:sam:100.0:ALERTED"));
  }

  @Test
  void eachPairsCrossingsAreHandedOutOnce() {
    table.add("guard", ALEX, 100.0, 0);
    final List<Set<Crossing>> handed = new ArrayList<>();
    table.forEachTakingCrossings(
        (watcher, player, value, state, crossed) -> handed.add(crossed), 1);
    table.forEachTakingCrossings(
        (watcher, player, value, state, crossed) -> handed.add(crossed), 2);
    assertEquals(
        List.of(Set.of(Crossing.NOTICED, Crossing.HALF_WAY, Crossing.ALERTED), Set.of()), handed);
  }

  private int pairs() {
    final List<String> seen = new ArrayList<>();
    table.forEachTakingCrossings((watcher, player, value, state, crossed) -> seen.add(watcher), 0);
    return seen.size();
  }

  @Test
  void aSightingIsKeptOnlyForAPairThatExists() {
    final PairTable<String> table = new PairTable<>(FallRule.of(40, 10.0));
    table.saw("guard", ALEX, new Vec3d(1.0, 2.0, 3.0), 5);
    assertTrue(table.lastSighting("guard", ALEX).isEmpty());
    table.set("guard", ALEX, 60.0, 6);
    table.saw("guard", ALEX, new Vec3d(1.0, 2.0, 3.0), 7);
    assertEquals(
        new LastSighting(new Vec3d(1.0, 2.0, 3.0), 7, 60.0),
        table.lastSighting("guard", ALEX).orElseThrow());
  }

  @Test
  void playersOfListsEveryPlayerAWatcherIsAwareOf() {
    final PairTable<String> table = new PairTable<>(FallRule.of(40, 10.0));
    table.set("guard", ALEX, 10.0, 0);
    table.set("guard", SAM, 20.0, 0);
    table.set("clerk", SAM, 20.0, 0);
    assertEquals(Set.of(ALEX, SAM), table.playersOf("guard"));
    assertEquals(Set.of(), table.playersOf("nobody"));
  }

  @Test
  void clearBelowForgetsOnlyPairsUnderTheValue() {
    final PairTable<String> table = new PairTable<>(FallRule.of(40, 10.0));
    table.set("guard", ALEX, 99.0, 0);
    table.set("guard", SAM, 100.0, 0);
    table.clearBelow("guard", 100.0);
    assertEquals(0.0, table.value("guard", ALEX));
    assertEquals(100.0, table.value("guard", SAM));
    table.clearBelow("guard", 101.0);
    assertEquals(Set.of(), table.playersOf("guard"));
  }
}
