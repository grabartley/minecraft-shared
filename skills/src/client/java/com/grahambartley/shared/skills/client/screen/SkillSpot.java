package com.grahambartley.shared.skills.client.screen;

import java.util.ArrayList;
import java.util.List;

record SkillSpot(SkillView skill, int band, int x, int y, int size) {

  static List<SkillSpot> of(final TabView view, final SkillLayout layout, final int scroll) {
    final List<SkillSpot> spots = new ArrayList<>();
    for (int band = 0; band < view.bands().size(); band++) {
      final int index = band;
      view.bands()
          .get(band)
          .skills()
          .forEach(
              (id, skill) ->
                  spots.add(
                      new SkillSpot(
                          view.skills().get(id),
                          index,
                          layout.nodeX(skill.column()),
                          layout.nodeY(index, skill.row(), scroll),
                          layout.frame())));
    }
    return spots;
  }

  boolean contains(final double mouseX, final double mouseY) {
    return mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
  }

  int middle() {
    return y + size / 2;
  }
}
