package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.api.AwarenessSearchGoal.Candidate;
import com.grahambartley.shared.awareness.api.AwarenessSearchGoal.Choice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AwarenessSearchGoalTest {

  private static final UUID ALEX = new UUID(0L, 1L);
  private static final UUID SAM = new UUID(0L, 2L);

  @Test
  void anAlertedFollowerFollowsWhetherOrNotItSeesThePlayer() {
    assertEquals(Choice.FOLLOW, AwarenessSearchGoal.next(true, true));
    assertEquals(Choice.FOLLOW, AwarenessSearchGoal.next(true, false));
  }

  @Test
  void seeingThePlayerAgainStopsTheSearch() {
    assertEquals(Choice.STOP, AwarenessSearchGoal.next(false, true));
  }

  @Test
  void outOfSightTheSearchCarriesOn() {
    assertEquals(Choice.CARRY_ON, AwarenessSearchGoal.next(false, false));
  }

  @Test
  void theQuarryIsTheHighestValuedPlayerWorthSearchingFor() {
    assertEquals(
        Optional.of(SAM),
        AwarenessSearchGoal.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 80.0, false, true))));
  }

  @Test
  void aPlayerNeitherFollowedNorSearchedForIsNeverTheQuarry() {
    assertEquals(
        Optional.of(ALEX),
        AwarenessSearchGoal.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 90.0, false, false))));
  }

  @Test
  void aFollowedPlayerCanBeTheQuarry() {
    assertEquals(
        Optional.of(SAM),
        AwarenessSearchGoal.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 100.0, true, false))));
  }

  @Test
  void noCandidatesMeansNoQuarry() {
    assertEquals(Optional.empty(), AwarenessSearchGoal.quarry(List.of()));
  }
}
