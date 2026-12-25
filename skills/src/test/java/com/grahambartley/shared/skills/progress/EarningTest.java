package com.grahambartley.shared.skills.progress;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class EarningTest {

  private static final PointCurve DOUBLING = new PointCurve(100, 100.0);

  @DisplayName("Experience carries over, and one award can give several points")
  @ParameterizedTest(name = "{0} earned with {1}, plus {2}: {3} earned with {4}")
  @CsvSource({
    "0, 0, 99, 0, 99",
    "0, 0, 100, 1, 0",
    "0, 60, 60, 1, 20",
    "1, 0, 199.5, 1, 199.5",
    "0, 0, 750, 3, 50",
    "2, 10, 0, 2, 10",
  })
  void awards(
      final int earned,
      final double experience,
      final double amount,
      final int earnedAfter,
      final double experienceAfter) {
    final PoolProgress before = PoolProgress.EMPTY.withEarned(earned).withExperience(experience);
    assertEquals(
        PoolProgress.EMPTY.withEarned(earnedAfter).withExperience(experienceAfter),
        Earning.add(before, amount, DOUBLING, Earning.NO_CAP).after());
  }

  @Test
  @DisplayName("Given points do not raise the cost of the next earned point")
  void givenPoints() {
    final PoolProgress after =
        Earning.add(PoolProgress.EMPTY.withGiven(50), 100.0, DOUBLING, Earning.NO_CAP).after();
    assertEquals(PoolProgress.EMPTY.withGiven(50).withEarned(1), after);
  }

  @Test
  @DisplayName("Earning stops at the cap and what is over is not kept")
  void cap() {
    final PoolProgress after = Earning.add(PoolProgress.EMPTY, 10_000.0, DOUBLING, 2).after();
    assertEquals(PoolProgress.EMPTY.withEarned(2), after);
    assertSame(after, Earning.add(after, 10_000.0, DOUBLING, 2).after());
  }

  @Test
  @DisplayName("Given points count toward the cap, and a full player keeps the experience they had")
  void givenPointsFill() {
    final PoolProgress full = PoolProgress.EMPTY.withGiven(2).withExperience(30.0);
    assertSame(full, Earning.add(full, 500.0, DOUBLING, 2).after());
  }

  @Test
  @DisplayName("No award goes past the most points a player can hold")
  void mostPoints() {
    final PoolProgress after =
        Earning.add(PoolProgress.EMPTY, 1.0e9, new PointCurve(1, 0.0), Earning.NO_CAP).after();
    assertEquals(PoolProgress.EMPTY.withEarned(PoolProgress.MAX_POINTS), after);
  }

  @DisplayName("What is kept is the whole award, or only what fitted under the cap")
  @ParameterizedTest(name = "{0} earned with {1}, plus {2} and room for {3} points: {4} kept")
  @CsvSource({
    "0, 0, 50, 10, 50",
    "0, 50, 50, 10, 50",
    "0, 60, 60, 10, 60",
    "0, 0, 750, 10, 750",
    "0, 0, 10000, 2, 300",
    "1, 150, 10000, 2, 50",
    "2, 30, 500, 2, 0",
    "0, 0.1, 4, 10, 4",
    "0, 350, 10, 1, 0",
    "0, 95, 10, 1, 5",
  })
  void kept(
      final int earned,
      final double experience,
      final double amount,
      final int wanted,
      final double kept) {
    final PoolProgress before = PoolProgress.EMPTY.withEarned(earned).withExperience(experience);
    assertEquals(kept, Earning.add(before, amount, DOUBLING, wanted).kept());
  }

  @Test
  @DisplayName("The cap counts every rank still to learn in the pool, and nothing else")
  void pointsWanted() {
    final String ranks = ",icon:'test:i',column:0,row:0,ranks:[{cost:1},{cost:2},{cost:4}]}";
    final SkillData data =
        new TestData()
            .tree("one", "{pool:'test:pool'}")
            .tree("two", "{pool:'test:pool'}")
            .tree("other", "{pool:'test:other'}")
            .branch("one", "{tree:'test:one'}")
            .branch("two", "{tree:'test:two'}")
            .branch("shut", "{tree:'test:two',learnable:false}")
            .branch("other", "{tree:'test:other'}")
            .skill("a", "{branch:'test:one'" + ranks)
            .skill("b", "{branch:'test:two'" + ranks)
            .skill("c", "{branch:'test:shut'" + ranks)
            .skill("d", "{branch:'test:other'" + ranks)
            .skill("e", "{branch:'test:gone'" + ranks)
            .build();
    assertEquals(14, Earning.pointsWanted(data, id("pool"), PoolProgress.EMPTY));
    assertEquals(11, Earning.pointsWanted(data, id("pool"), learned(PoolProgress.EMPTY, "a", "a")));
  }
}
