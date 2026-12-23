package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.Power;
import com.grahambartley.shared.skills.api.SkillNames;
import com.grahambartley.shared.skills.client.api.SkillTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.SharedConstants;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Language;

record SkillCard(
    SkillView view,
    List<Text> now,
    List<Text> next,
    List<Text> notes,
    boolean placeable,
    boolean byMouse) {

  private static final String KEY = "gb_skills.screen.card.";

  static SkillCard of(
      final SkillView view,
      final RankLinesAt rankText,
      final List<Text> notes,
      final boolean placeable,
      final boolean byMouse) {
    final int rank = view.rank();
    return new SkillCard(
        view,
        rank > 0 ? rankText.lines(rank) : List.of(),
        rank < view.skill().maxRank() ? rankText.lines(rank + 1) : List.of(),
        notes,
        placeable,
        byMouse);
  }

  @FunctionalInterface
  interface RankLinesAt {
    List<Text> lines(int rank);
  }

  List<Text> lines(final SkillTheme theme) {
    final List<Text> lines = new ArrayList<>();
    lines.add(SkillNames.skill(view.id()).withColor(theme.titleColour()));
    lines.addAll(details(theme));
    return lines;
  }

  List<Text> details(final SkillTheme theme) {
    final int muted = theme.mutedColour();
    final List<Text> lines = new ArrayList<>();
    final String description = SkillNames.descriptionKey(view.id());
    if (Language.getInstance().hasTranslation(description)) {
      lines.add(Text.translatable(description).withColor(muted));
    }
    lines.add(line("rank", view.rank(), view.skill().maxRank()));
    section(lines, "now", muted, now);
    section(lines, view.rank() > 0 ? "next" : "first", muted, next);
    view.skill().power().ifPresent(power -> power(lines, power));
    view.skill().ranks().stream()
        .skip(view.rank())
        .findFirst()
        .ifPresent(rank -> lines.add(line("cost", rank.cost())));
    if (!view.skill().requires().isEmpty()) {
      lines.add(
          line(
              "needs",
              Texts.join(
                  view.skill().requires(), Text.literal(", "), id -> (Text) SkillNames.skill(id))));
    }
    lines.addAll(notes);
    lines.add(status(theme));
    hints().forEach(hint -> lines.add(hint.copy().withColor(muted)));
    return lines;
  }

  List<Text> hints() {
    final String input = byMouse ? "mouse" : "keys";
    final List<Text> hints = new ArrayList<>();
    if (view.isAvailable()) {
      hints.add(line("learn." + input));
    }
    if (placeable) {
      hints.add(line("place." + input));
    }
    return hints;
  }

  private Text status(final SkillTheme theme) {
    final Optional<LearnRefusal> blocked =
        view.refusal().filter(refusal -> !refusal.equals(LearnRefusal.ALREADY_LEARNED));
    if (blocked.isPresent()) {
      return blocked.get().text().copy().withColor(theme.refusedColour());
    }
    return Text.translatable(view.state().translationKey())
        .withColor(view.isAvailable() ? theme.availableColour() : theme.learnedColour());
  }

  private static void section(
      final List<Text> lines, final String title, final int colour, final List<Text> body) {
    if (!body.isEmpty()) {
      lines.add(line(title).withColor(colour));
      IntStream.range(0, body.size())
          .mapToObj(index -> Text.literal(" ").append(body.get(index)))
          .forEach(lines::add);
    }
  }

  private static void power(final List<Text> lines, final Power power) {
    if (power.lastTicks() > 0) {
      lines.add(line("lasts", seconds(power.lastTicks())));
    }
    if (power.cooldownTicks() > 0) {
      lines.add(line("cooldown", seconds(power.cooldownTicks())));
    }
  }

  private static String seconds(final int ticks) {
    return RankLines.number((double) ticks / SharedConstants.TICKS_PER_SECOND);
  }

  private static MutableText line(final String name, final Object... values) {
    return Text.translatable(KEY + name, values);
  }
}
