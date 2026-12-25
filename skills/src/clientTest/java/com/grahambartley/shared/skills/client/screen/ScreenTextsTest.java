package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ScreenTextsTest {

  @Test
  @DisplayName("The narrator hears a skill's name, rank, highest rank and state")
  void skill() {
    final SkillData data = TestData.oneBranch().skill("dash", 0, 0).build();
    final Text said = ScreenTexts.skillNarration(ScreenData.skill("dash", data, 1));
    assertEquals("gb_skills.narration.skill", ScreenData.key(said));
    assertEquals(
        List.of("skill.test.dash", "1", "1", "gb_skills.screen.state.learned"),
        ScreenData.values(said).stream()
            .map(value -> value instanceof final Text text ? ScreenData.key(text) : "" + value)
            .toList());
  }

  @Test
  @DisplayName("A slot's card names its power and the way to move it with the input in use")
  void slot() {
    assertEquals(
        List.of("skill.test.dash", "gb_skills.screen.slot.filled.mouse"),
        card(Optional.of(id("dash")), true));
    assertEquals(
        List.of("skill.test.dash", "gb_skills.screen.slot.filled.keys"),
        card(Optional.of(id("dash")), false));
    assertEquals(
        List.of("gb_skills.screen.slot.empty", "gb_skills.screen.slot.empty.mouse"),
        card(Optional.empty(), true));
  }

  private static List<String> card(final Optional<Identifier> power, final boolean byMouse) {
    return ScreenTexts.slotCard(power, SkillTheme.DEFAULT, byMouse).stream()
        .map(ScreenData::key)
        .toList();
  }
}
