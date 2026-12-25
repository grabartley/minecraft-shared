package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillSpotTest {

  private final TabView view =
      ScreenData.view(
          ScreenData.TAB,
          TestData.oneBranch()
              .branch("next", "{tree:'test:tree',order:1}")
              .skill("first", 0, 0)
              .skillIn("next", "second", 1, 2)
              .build(),
          Optional.empty());
  private final SkillLayout layout = ScreenData.layout(view, 427, 240);

  @Test
  @DisplayName("Each skill gets the place of its band, column and row, moved by the scroll")
  void places() {
    final List<SkillSpot> spots = SkillSpot.of(view, layout, 12);
    assertEquals(2, spots.size());
    final SkillSpot second = spots.get(1);
    assertEquals(1, second.band());
    assertEquals(layout.nodeX(1), second.x());
    assertEquals(layout.nodeY(1, 2, 0) - 12, second.y());
    assertEquals(second.y() + layout.frame() / 2, second.middle());
  }

  @Test
  @DisplayName("A spot holds its own frame and nothing beside it")
  void contains() {
    final SkillSpot spot = SkillSpot.of(view, layout, 0).getFirst();
    assertTrue(spot.contains(spot.x(), spot.y()));
    assertTrue(spot.contains(spot.x() + spot.size() - 0.5, spot.y() + spot.size() - 0.5));
    assertFalse(spot.contains(spot.x() + spot.size(), spot.y()));
    assertFalse(spot.contains(spot.x(), spot.y() - 1));
  }
}
