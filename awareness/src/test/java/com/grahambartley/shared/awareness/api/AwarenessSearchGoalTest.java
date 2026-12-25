package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.api.AwarenessSearchGoal.Candidate;
import com.grahambartley.shared.awareness.api.AwarenessSearchGoal.Choice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AwarenessSearchGoalTest {

  private static final UUID ALEX = new UUID(0L, 1L);
  private static final UUID SAM = new UUID(0L, 2L);

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "an alerted follower follows a player it sees, true, true, FOLLOW",
    "an alerted follower follows a player it cannot see, true, false, FOLLOW",
    "seeing the player again stops the search, false, true, STOP",
    "out of sight the search carries on, false, false, CARRY_ON"
  })
  void followingComesFirstThenSightEndsTheSearch(
      final String shows, final boolean following, final boolean inSight, final Choice choice) {
    assertEquals(choice, AwarenessSearchGoal.next(following, inSight));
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
