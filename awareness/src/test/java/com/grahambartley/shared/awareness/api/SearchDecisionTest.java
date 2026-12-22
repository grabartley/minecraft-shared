package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.awareness.api.SearchDecision.Candidate;
import com.grahambartley.shared.awareness.api.SearchDecision.Choice;
import com.grahambartley.shared.awareness.api.SearchDecision.Facts;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SearchDecisionTest {

  private static final UUID ALEX = new UUID(0L, 1L);
  private static final UUID SAM = new UUID(0L, 2L);

  @Test
  void anAlertedFollowerFollowsWhetherOrNotItSeesThePlayer() {
    assertEquals(Choice.FOLLOW, SearchDecision.next(new Facts(true, true, false, 10, 10)));
    assertEquals(Choice.FOLLOW, SearchDecision.next(new Facts(true, false, true, 10, 5)));
  }

  @Test
  void seeingThePlayerAgainStopsTheSearch() {
    assertEquals(Choice.STOP, SearchDecision.next(new Facts(false, true, false, 20, 10)));
  }

  @Test
  void losingThePlayerAgainAtANewSpotSearchesThere() {
    assertEquals(Choice.SEARCH_AGAIN, SearchDecision.next(new Facts(false, false, true, 20, 10)));
  }

  @Test
  void theSameSightingCarriesOnTheSearch() {
    assertEquals(Choice.CARRY_ON, SearchDecision.next(new Facts(false, false, true, 10, 10)));
  }

  @Test
  void aNewerSightingBelowHalfWayDoesNotStartAnotherSearch() {
    assertEquals(Choice.CARRY_ON, SearchDecision.next(new Facts(false, false, false, 20, 10)));
  }

  @Test
  void theQuarryIsTheHighestValuedPlayerWorthSearchingFor() {
    assertEquals(
        Optional.of(SAM),
        SearchDecision.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 80.0, false, true))));
  }

  @Test
  void aPlayerNeitherFollowedNorSearchedForIsNeverTheQuarry() {
    assertEquals(
        Optional.of(ALEX),
        SearchDecision.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 90.0, false, false))));
  }

  @Test
  void aFollowedPlayerCanBeTheQuarry() {
    assertEquals(
        Optional.of(SAM),
        SearchDecision.quarry(
            List.of(
                new Candidate(ALEX, 60.0, false, true), new Candidate(SAM, 100.0, true, false))));
  }

  @Test
  void noCandidatesMeansNoQuarry() {
    assertEquals(Optional.empty(), SearchDecision.quarry(List.of()));
  }
}
