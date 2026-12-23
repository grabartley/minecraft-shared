package com.grahambartley.shared.skills.progress;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ForgettingTest {

  private static final PointCurve FLAT = new PointCurve(100, 0.0);
  private static final LearnedSkill A1 = new LearnedSkill(id("a"), 1);
  private static final LearnedSkill B1 = new LearnedSkill(id("b"), 2);
  private static final LearnedSkill A2 = new LearnedSkill(id("a"), 3);
  private static final PoolProgress OWNED =
      PoolProgress.EMPTY
          .withEarned(6)
          .withGiven(2)
          .withExperience(4.5)
          .withLearned(List.of(A1, B1, A2))
          .withBar(PowerBar.EMPTY.with(0, id("b")).with(1, id("a")).with(2, id("other")));

  @Test
  @DisplayName("Forgetting everything gives every point back and clears those skills' slots")
  void all() {
    final Forgetting.Result result = Forgetting.all(OWNED);
    assertEquals(List.of(A2, B1, A1), result.forgotten());
    assertEquals(8, result.progress().free());
    assertEquals(4.5, result.progress().experience());
    assertEquals(PowerBar.EMPTY.with(2, id("other")), result.progress().bar().orElseThrow());
  }

  @DisplayName(
      "Unspent points go first, then the newest skills, and the rest of a price comes back")
  @ParameterizedTest(name = "taking {0}: {1} skills left, {2} earned, {3} given, {4} free")
  @CsvSource({
    "0, 3, 6, 2, 2",
    "2, 3, 4, 2, 0",
    "3, 2, 3, 2, 2",
    "5, 2, 1, 2, 0",
    "6, 1, 0, 2, 1",
    "7, 1, 0, 1, 0",
    "8, 0, 0, 0, 0",
    "50, 0, 0, 0, 0",
  })
  void take(final int points, final int skills, final int earned, final int given, final int free) {
    final Forgetting.Result result = Forgetting.take(OWNED, points, FLAT);
    assertEquals(skills, result.progress().learned().size());
    assertEquals(earned, result.progress().earned());
    assertEquals(given, result.progress().given());
    assertEquals(free, result.progress().free());
  }

  @Test
  @DisplayName("Losing a later rank keeps the skill's slot, losing its first rank clears it")
  void slots() {
    assertEquals(OWNED.bar(), Forgetting.take(OWNED, 3, FLAT).progress().bar());
    assertEquals(
        PowerBar.EMPTY.with(1, id("a")).with(2, id("other")),
        Forgetting.take(OWNED, 6, FLAT).progress().bar().orElseThrow());
  }

  @Test
  @DisplayName("A player stays as far through the next point when it gets cheaper")
  void experience() {
    final PoolProgress rich = PoolProgress.EMPTY.withEarned(3).withExperience(600.0);
    final PoolProgress poorer = Forgetting.take(rich, 2, new PointCurve(100, 100.0)).progress();
    assertEquals(PoolProgress.EMPTY.withEarned(1).withExperience(150.0), poorer);
  }

  @Test
  @DisplayName("Clearing takes everything, names the skills and keeps the pool's revision")
  void clear() {
    final Forgetting.Result result = Forgetting.clear(OWNED, 2);
    assertEquals(List.of(A2, B1, A1), result.forgotten());
    assertEquals(PoolProgress.EMPTY.withRevision(2), result.progress());
  }

  @Test
  @DisplayName("A new revision gives everything back and is remembered")
  void upgrade() {
    final Forgetting.Result result = Forgetting.upgrade(OWNED, 2);
    assertEquals(List.of(A2, B1, A1), result.forgotten());
    assertEquals(2, result.progress().revision());
    assertEquals(6, result.progress().earned());
  }
}
