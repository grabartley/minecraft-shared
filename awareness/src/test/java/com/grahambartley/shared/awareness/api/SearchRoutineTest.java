package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class SearchRoutineTest {

  private static final Vec3d SPOT = new Vec3d(3.0, 64.0, 7.0);

  @Test
  void startsDone() {
    assertEquals(SearchRoutine.Step.DONE, new SearchRoutine().step());
  }

  @Test
  void walksToTheSpotFirst() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    assertEquals(SearchRoutine.Step.WALK, routine.step());
    assertEquals(SPOT, routine.spot());
  }

  @Test
  void looksFourWaysNinetyDegreesApartForAQuarterOfAFiveSecondTurnEach() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    routine.arrived(10.0f);
    assertEquals(SearchRoutine.Step.LOOK, routine.step());
    for (int turn = 0; turn < SearchRoutine.TURNS; turn++) {
      for (int tick = 0; tick < SearchRoutine.TURN_TICKS; tick++) {
        assertEquals(10.0f + 90.0f * turn, routine.lookYaw());
        assertEquals(SearchRoutine.Step.LOOK, routine.step());
        routine.tickLook();
      }
    }
    assertEquals(SearchRoutine.Step.RETURN, routine.step());
  }

  @Test
  void eachLookLastsOneAndAQuarterSeconds() {
    assertEquals(25, SearchRoutine.TURN_TICKS);
    assertEquals(4, SearchRoutine.TURNS);
  }

  @Test
  void isDoneOnceHome() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    routine.arrived(0.0f);
    for (int tick = 0; tick < SearchRoutine.TURNS * SearchRoutine.TURN_TICKS; tick++) {
      routine.tickLook();
    }
    routine.home();
    assertEquals(SearchRoutine.Step.DONE, routine.step());
  }

  @Test
  void stepsOnlyMoveInOrder() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    routine.home();
    routine.tickLook();
    assertEquals(SearchRoutine.Step.WALK, routine.step());
    routine.arrived(0.0f);
    routine.arrived(90.0f);
    assertEquals(0.0f, routine.lookYaw());
  }

  @Test
  void walkingToANewSpotStartsAgain() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    routine.arrived(0.0f);
    routine.tickLook();
    final Vec3d next = new Vec3d(9.0, 64.0, 9.0);
    routine.walkTo(next);
    assertEquals(SearchRoutine.Step.WALK, routine.step());
    assertEquals(next, routine.spot());
  }

  @Test
  void stopEndsIt() {
    final SearchRoutine routine = new SearchRoutine();
    routine.walkTo(SPOT);
    routine.stop();
    assertEquals(SearchRoutine.Step.DONE, routine.step());
    assertNull(routine.spot());
  }
}
