package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SkillThemeTest {

  private static final Identifier A = Identifier.of("test:a");
  private static final Identifier B = Identifier.of("test:b");
  private static final Identifier C = Identifier.of("test:c");

  static Stream<Identifier> defaultSprites() {
    final SkillTheme theme = SkillTheme.DEFAULT;
    return Stream.of(
        theme.panel(),
        theme.header(),
        theme.experienceBar(),
        theme.experienceFill(),
        theme.scrollerTrack(),
        theme.scroller(),
        theme.hoveredScroller(),
        theme.tab(),
        theme.hoveredTab(),
        theme.selectedTab(),
        theme.learnedFrame(),
        theme.availableFrame(),
        theme.lockedFrame(),
        theme.rankPip(),
        theme.emptyPip(),
        theme.slot(),
        theme.emptySlot(),
        theme.liftedSlot(),
        theme.targetSlot());
  }

  @ParameterizedTest
  @MethodSource("defaultSprites")
  @DisplayName("Every sprite of the default theme exists")
  void spritesExist(final Identifier sprite) {
    assertNotNull(
        getClass()
            .getResource(
                "/assets/"
                    + sprite.getNamespace()
                    + "/textures/gui/sprites/"
                    + sprite.getPath()
                    + ".png"));
  }

  @Test
  @DisplayName("The three states of a skill have three different frames")
  void statesDiffer() {
    final SkillTheme theme = SkillTheme.DEFAULT;
    final Set<Identifier> frames =
        new HashSet<>(List.of(theme.learnedFrame(), theme.availableFrame(), theme.lockedFrame()));
    assertEquals(3, frames.size());
  }

  @Test
  @DisplayName("A theme changes the parts it names and keeps the default for the rest")
  void changes() {
    final SkillTheme theme =
        SkillTheme.builder()
            .frames(20, A, B, C)
            .tabs(C, B, A)
            .textColours(1, 2, 3)
            .stateColours(4, 5, 6)
            .build();
    assertEquals(20, theme.frameSize());
    assertEquals(
        List.of(A, B, C),
        List.of(theme.learnedFrame(), theme.availableFrame(), theme.lockedFrame()));
    assertEquals(List.of(C, B, A), List.of(theme.tab(), theme.hoveredTab(), theme.selectedTab()));
    assertEquals(
        List.of(1, 2, 3, 4, 5, 6),
        List.of(
            theme.titleColour(),
            theme.textColour(),
            theme.mutedColour(),
            theme.learnedColour(),
            theme.availableColour(),
            theme.refusedColour()));
    assertEquals(SkillTheme.DEFAULT.panel(), theme.panel());
    assertEquals(SkillTheme.DEFAULT.lines(), theme.lines());
  }

  @Test
  @DisplayName("A frame too small for its icon or too big for the tree is refused")
  void frameSize() {
    final SkillTheme.Builder builder = SkillTheme.builder();
    assertThrows(IllegalArgumentException.class, () -> builder.frames(15, A, B, C));
    assertThrows(IllegalArgumentException.class, () -> builder.frames(33, A, B, C));
  }
}
