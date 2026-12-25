package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillCardTest {

  private static final String CARD = "gb_skills.screen.card.";
  private static final Text NOTE = Text.translatable("test.note");
  private static final SkillData DATA =
      TestData.oneBranch()
          .power("power", 0, ",cooldown_ticks:50,last_ticks:20")
          .skill(
              "ranked",
              "{branch:'test:branch',icon:'test:icon',column:1,row:0,requires:['test:power'],"
                  + "ranks:[{cost:1},{cost:2},{cost:3}]}")
          .build();

  @Test
  @DisplayName("A new skill shows its first rank, that rank's cost, its needs and why it is locked")
  void locked() {
    final List<Text> lines = card("ranked", 0, Optional.of(LearnRefusal.NEEDS_SKILL), false);
    assertEquals(
        List.of(
            "skill.test.ranked",
            CARD + "rank",
            CARD + "first",
            " rank 1",
            CARD + "cost",
            CARD + "needs",
            "test.note",
            "skill_refusal.gb_skills.needs_skill"),
        keys(lines));
    assertEquals(List.of(0, 3), ScreenData.values(lines.get(1)));
    assertEquals(List.of(1), ScreenData.values(lines.get(4)));
  }

  @Test
  @DisplayName("A skill between ranks shows what it does now, what comes next and the next cost")
  void betweenRanks() {
    final List<Text> lines = card("ranked", 1, Optional.empty(), false);
    assertEquals(
        List.of(
            "skill.test.ranked",
            CARD + "rank",
            CARD + "now",
            " rank 1",
            CARD + "next",
            " rank 2",
            CARD + "cost",
            CARD + "needs",
            "test.note",
            "gb_skills.screen.state.available",
            CARD + "learn.mouse"),
        keys(lines));
    assertEquals(List.of(2), ScreenData.values(lines.get(6)));
  }

  @Test
  @DisplayName("A full skill shows no next rank and no cost, and a power shows its times")
  void full() {
    final List<Text> lines = card("power", 1, Optional.of(LearnRefusal.ALREADY_LEARNED), true);
    assertEquals(
        List.of(
            "skill.test.power",
            CARD + "rank",
            CARD + "now",
            " rank 1",
            CARD + "lasts",
            CARD + "cooldown",
            "test.note",
            "gb_skills.screen.state.learned",
            CARD + "place.mouse"),
        keys(lines));
    assertEquals(List.of("1"), ScreenData.values(lines.get(4)));
    assertEquals(List.of("2.5"), ScreenData.values(lines.get(5)));
  }

  @Test
  @DisplayName("Hints name the keys when the player uses the keyboard")
  void keyboardHints() {
    final SkillView view = view("ranked", 0, Optional.empty());
    assertEquals(
        List.of(CARD + "learn.keys", CARD + "place.keys"),
        keys(SkillCard.of(view, SkillCardTest::rank, List.of(), true, false).hints()));
  }

  private static List<Text> card(
      final String name,
      final int rank,
      final Optional<LearnRefusal> refusal,
      final boolean placeable) {
    return SkillCard.of(
            view(name, rank, refusal), SkillCardTest::rank, List.of(NOTE), placeable, true)
        .lines(SkillTheme.DEFAULT);
  }

  private static SkillView view(
      final String name, final int rank, final Optional<LearnRefusal> refusal) {
    return SkillView.of(id(name), DATA.skills().get(id(name)), rank, refusal);
  }

  private static List<Text> rank(final int rank) {
    return List.of(Text.literal("rank " + rank));
  }

  private static List<String> keys(final List<Text> lines) {
    return lines.stream().map(ScreenData::key).toList();
  }
}
