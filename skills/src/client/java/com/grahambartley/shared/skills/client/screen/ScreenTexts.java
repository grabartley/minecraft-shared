package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillNames;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class ScreenTexts {

  static final Text EXPERIENCE_HINT = Text.translatable("gb_skills.screen.experience.hint");
  private static final Text EMPTY_SLOT = Text.translatable("gb_skills.screen.slot.empty");

  private ScreenTexts() {}

  static Text points(final String earned, final String spent) {
    return Text.translatable("gb_skills.screen.points", earned, spent);
  }

  static Text freePoints(final PoolProgress progress) {
    return Text.translatable("gb_skills.screen.free_points", progress.free());
  }

  static Text experience(final TabView view) {
    return Text.translatable(
        "gb_skills.screen.experience",
        (int) Math.floor(view.progress().experience()),
        view.pointCost());
  }

  static List<Text> slotCard(
      final Optional<Identifier> power, final SkillTheme theme, final boolean byMouse) {
    return List.of(
        slotContent(power).copy().withColor(theme.titleColour()),
        slotHint(power.isPresent(), byMouse).copy().withColor(theme.mutedColour()));
  }

  static Text slotNarration(final int slot, final Optional<Identifier> power) {
    return Text.translatable(
        "gb_skills.narration.slot",
        slot + 1,
        SkillKeys.power(slot).getBoundKeyLocalizedText(),
        slotContent(power));
  }

  static Text slotHint(final boolean filled, final boolean byMouse) {
    return Text.translatable(
        "gb_skills.screen.slot." + (filled ? "filled." : "empty.") + (byMouse ? "mouse" : "keys"));
  }

  static Text skillNarration(final SkillView skill) {
    return Text.translatable(
        "gb_skills.narration.skill",
        SkillNames.skill(skill.id()),
        skill.rank(),
        skill.skill().maxRank(),
        Text.translatable(skill.state().translationKey()));
  }

  static Text carrying(final Identifier power) {
    return Text.translatable("gb_skills.narration.carrying", SkillNames.skill(power));
  }

  private static Text slotContent(final Optional<Identifier> power) {
    return power.<Text>map(SkillNames::skill).orElse(EMPTY_SLOT);
  }
}
