package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;

final class ScreenData {

  static final SkillTab TAB = tab("screen_data");
  static final SkillTab OTHER_TAB = tab("screen_data_other");

  private ScreenData() {}

  static SkillTab tab(final String pool) {
    return SkillTab.builder(
            SkillPool.builder(id(pool), new PointCurve(10, 0.0)).register(),
            Text.literal(pool),
            id("icon"))
        .register();
  }

  static SkillView skill(final String name, final SkillData data, final int rank) {
    final Skill skill = data.skills().get(id(name));
    return SkillView.of(
        id(name), skill, rank, rank > 0 ? Optional.of(LearnRefusal.ALREADY_LEARNED) : NEEDS);
  }

  static TabView view(final SkillTab tab, final SkillData data, final Optional<PowerBar> bar) {
    final Map<Identifier, SkillView> skills = new LinkedHashMap<>();
    data.skills().forEach((id, skill) -> skills.put(id, SkillView.of(id, skill, 0, NEEDS)));
    return new TabView(
        data,
        tab,
        Band.of(data, TestData.POOL.id(), tree -> true),
        skills,
        Map.of(),
        PoolProgress.EMPTY,
        10,
        bar,
        List.of());
  }

  static SkillLayout layout(final TabView view, final int width, final int height) {
    return SkillLayout.of(
        width,
        height,
        new SkillLayout.Needs(
            view.bands().stream().map(Band::lanes).toList(),
            Band.columns(view.bands()),
            26,
            150,
            80,
            true,
            view.bar().isPresent(),
            0));
  }

  static String key(final Text text) {
    return text.getContent() instanceof final TranslatableTextContent content
        ? content.getKey()
        : text.getString();
  }

  static List<Object> values(final Text text) {
    return List.of(((TranslatableTextContent) text.getContent()).getArgs());
  }

  private static final Optional<LearnRefusal> NEEDS = Optional.of(LearnRefusal.NEEDS_SKILL);
}
