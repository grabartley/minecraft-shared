package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.ScreenRect;

final class ScreenPlan {

  private ScreenPlan() {}

  static SkillLayout layout(
      final TextRenderer text,
      final int width,
      final int height,
      final TabView view,
      final boolean tabs) {
    return SkillLayout.of(
        width,
        height,
        new SkillLayout.Needs(
            view.bands().stream().map(Band::lanes).toList(),
            Band.columns(view.bands()),
            view.tab().theme().frameSize(),
            PanelPainter.points(text, 0, 0).width(),
            TreePainter.bannerWidth(text, view),
            tabs,
            view.bar().isPresent(),
            PanelPainter.footerHeight(view.tab())));
  }

  static TabRow tabRow(
      final TextRenderer text, final SkillLayout layout, final List<SkillTab> tabs) {
    return TabRow.of(
        layout.left(),
        layout.top(),
        layout.width(),
        tabs.stream().map(tab -> text.getWidth(tab.name())).toList());
  }

  static ScreenRect place(
      final Target target, final ScreenSpots.Box box, final SkillLayout layout) {
    final int below = target instanceof Target.OfSlot ? layout.maxScroll() : 0;
    return new ScreenRect(box.x(), box.y() + below, box.width(), box.height());
  }
}
