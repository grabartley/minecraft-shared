package com.grahambartley.shared.skills.effect;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillConditions;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillRank;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ActiveSkillsTest {

  private static final Identifier QUIET = id("quiet");
  private static SkillData data;

  @BeforeAll
  static void build() {
    SkillPool.builder(id("active/off"), new PointCurve(1, 0.0))
        .enabledWhen(player -> false)
        .register();
    SkillConditions.register(id("active/never"), player -> false);
    final String quiet =
        ",icon:'test:i',column:0,row:0,ranks:[{cost:1,values:{'test:quiet':0.25}},"
            + "{cost:1,values:{'test:quiet':0.5}}]}";
    data =
        new TestData()
            .tree("tree", "{pool:'test:pool'}")
            .tree("off", "{pool:'test:active/off'}")
            .tree("closed", "{pool:'test:pool',condition:'test:active/never'}")
            .branch("branch", "{tree:'test:tree'}")
            .branch("off", "{tree:'test:off'}")
            .branch("closed", "{tree:'test:closed'}")
            .skill("a", "{branch:'test:branch'" + quiet)
            .skill("b", "{branch:'test:branch'" + quiet)
            .skill("off", "{branch:'test:off'" + quiet)
            .skill("closed", "{branch:'test:closed'" + quiet)
            .build();
  }

  private static List<Double> quiet(final Map<Identifier, PoolProgress> progress) {
    final Map<Identifier, SkillRank> active =
        ActiveSkills.of(data, progress, ActiveSkills.workingTrees(data, progress, null));
    return ActiveSkills.values(active.values(), QUIET);
  }

  @Test
  @DisplayName("A later rank replaces the one before it, and other skills add their own number")
  void ranksReplace() {
    assertEquals(List.of(0.25), quiet(Map.of(id("pool"), learned(PoolProgress.EMPTY, "a"))));
    assertEquals(
        List.of(0.5, 0.25), quiet(Map.of(id("pool"), learned(PoolProgress.EMPTY, "a", "a", "b"))));
  }

  @Test
  @DisplayName(
      "Missing, switched off and closed skills, and those saved in another pool, do nothing")
  void inactive() {
    assertEquals(
        List.of(),
        quiet(
            Map.of(
                id("pool"),
                learned(PoolProgress.EMPTY, "gone", "closed", "off"),
                id("active/off"),
                learned(PoolProgress.EMPTY, "off", "a"))));
  }

  @Test
  @DisplayName("Only trees that are on, open and in a pool with progress work")
  void workingTrees() {
    assertEquals(
        Set.of(id("tree")),
        ActiveSkills.workingTrees(
            data,
            Map.of(id("pool"), PoolProgress.EMPTY, id("active/off"), PoolProgress.EMPTY),
            null));
    assertEquals(Set.of(), ActiveSkills.workingTrees(data, Map.of(), null));
  }
}
