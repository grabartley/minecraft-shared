package com.grahambartley.shared.skills.learn;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.LearnAttempt;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillConditions;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillLearningTest {

  private static final PoolProgress RICH = PoolProgress.EMPTY.withEarned(10);
  private static final LearnRefusal FIRST = new LearnRefusal(id("first"));
  private static final LearnRefusal SECOND = new LearnRefusal(id("second"));
  private static final PointCurve CURVE = new PointCurve(10, 0.0);

  private static SkillData data;

  @BeforeAll
  static void register() {
    SkillPool.builder(id("learn/off"), CURVE).enabledWhen(player -> false).register();
    SkillPool.builder(id("learn/checked"), CURVE)
        .check(attempt -> refuseWhen(attempt.progress().earned() == 7, FIRST))
        .check(attempt -> refuseWhen(attempt.progress().earned() >= 7, SECOND))
        .register();
    SkillConditions.register(id("learn/never"), player -> false);
    data =
        new TestData()
            .tree("open", "{pool:'test:pool'}")
            .tree("off", "{pool:'test:learn/off'}")
            .tree("closed", "{pool:'test:pool',condition:'test:learn/never'}")
            .tree("checked", "{pool:'test:learn/checked'}")
            .tree("poolless", "{pool:'test:learn/nobody'}")
            .branch("open", "{tree:'test:open'}")
            .branch("shut", "{tree:'test:open',learnable:false}")
            .branch("off", "{tree:'test:off'}")
            .branch("closed", "{tree:'test:closed'}")
            .branch("checked", "{tree:'test:checked'}")
            .branch("poolless", "{tree:'test:poolless'}")
            .skill(
                "a", "{branch:'test:open',icon:'test:i',column:0,row:0,ranks:[{cost:2},{cost:3}]}")
            .skillIn("open", "b", 1, 0, "a")
            .skillIn("shut", "shut", 0, 0)
            .skillIn("off", "off", 0, 0)
            .skillIn("closed", "closed", 0, 0)
            .skillIn("checked", "checked", 0, 0)
            .skillIn("poolless", "poolless", 0, 0)
            .skillIn("gone", "branchless", 0, 0)
            .build();
  }

  private static Optional<LearnRefusal> refuseWhen(
      final boolean refuse, final LearnRefusal refusal) {
    return refuse ? Optional.of(refusal) : Optional.empty();
  }

  private static Optional<LearnAttempt> attempt(
      final PoolProgress progress, final String skill, final int rank) {
    return SkillLearning.attempt(data, null, id(skill), rank, pool -> progress);
  }

  private static void expect(
      final LearnRefusal refusal, final PoolProgress progress, final String skill, final int rank) {
    assertEquals(
        Optional.ofNullable(refusal), SkillLearning.refusal(data, attempt(progress, skill, rank)));
  }

  @Test
  @DisplayName("A skill the player may have is learned for its price")
  void allowed() {
    expect(null, RICH, "a", 1);
    expect(null, learned(RICH, "a"), "a", 2);
    expect(null, learned(RICH, "a"), "b", 1);
    final PoolProgress after =
        SkillLearning.learned(attempt(learned(RICH, "a"), "a", 2).orElseThrow());
    assertEquals(
        RICH.withLearned(List.of(new LearnedSkill(id("a"), 1), new LearnedSkill(id("a"), 3))),
        after);
  }

  @Test
  @DisplayName("A skill that does not exist, or that nobody can learn")
  void unknown() {
    expect(LearnRefusal.UNKNOWN_SKILL, RICH, "nothing", 1);
    expect(LearnRefusal.UNKNOWN_SKILL, RICH, "branchless", 1);
    expect(LearnRefusal.UNKNOWN_SKILL, RICH, "poolless", 1);
    expect(LearnRefusal.UNKNOWN_SKILL, RICH, "shut", 1);
    expect(LearnRefusal.UNKNOWN_SKILL, RICH, "a", 3);
  }

  static Stream<Arguments> refused() {
    return Stream.of(
        Arguments.of("skills that are switched off", LearnRefusal.SWITCHED_OFF, "off", 1),
        Arguments.of("a tree the player may not use", LearnRefusal.TREE_CLOSED, "closed", 1),
        Arguments.of("an earlier rank is missing", LearnRefusal.NEEDS_RANK_BEFORE, "a", 2),
        Arguments.of("a needed skill is missing", LearnRefusal.NEEDS_SKILL, "b", 1));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("refused")
  @DisplayName("A skill the player may not have yet is refused with its own reason")
  void refuses(final String shows, final LearnRefusal refusal, final String skill, final int rank) {
    expect(refusal, RICH, skill, rank);
  }

  @Test
  @DisplayName("A rank the player has, so asking twice does not buy twice")
  void alreadyLearned() {
    expect(LearnRefusal.ALREADY_LEARNED, learned(RICH, "a"), "a", 1);
    expect(LearnRefusal.ALREADY_LEARNED, learned(RICH, "a", "a"), "a", 3);
    expect(LearnRefusal.ALREADY_LEARNED, RICH, "a", 0);
    expect(LearnRefusal.ALREADY_LEARNED, RICH, "a", -5);
  }

  @Test
  @DisplayName("Too few free points, counting given points and what was spent")
  void tooFewPoints() {
    expect(LearnRefusal.TOO_FEW_POINTS, PoolProgress.EMPTY.withEarned(1), "a", 1);
    expect(null, PoolProgress.EMPTY.withEarned(1).withGiven(1), "a", 1);
    expect(LearnRefusal.TOO_FEW_POINTS, learned(RICH.withEarned(3), "a"), "a", 2);
  }

  @Test
  @DisplayName("A mod's own checks run in order, before the points are counted")
  void ownChecks() {
    expect(FIRST, PoolProgress.EMPTY.withEarned(7), "checked", 1);
    expect(SECOND, PoolProgress.EMPTY.withEarned(8), "checked", 1);
    expect(LearnRefusal.TOO_FEW_POINTS, PoolProgress.EMPTY, "checked", 1);
    expect(null, PoolProgress.EMPTY.withEarned(6), "checked", 1);
  }
}
