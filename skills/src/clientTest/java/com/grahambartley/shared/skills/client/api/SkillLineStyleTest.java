package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillLineStyleTest {

  private static final SkillStroke UNLIT = SkillStroke.solid(1, 1);
  private static final SkillStroke LIT = SkillStroke.solid(1, 2);
  private static final SkillStroke EDGE = SkillStroke.solid(3, 3);

  @Test
  @DisplayName("A line style starts with no edge and no reach and can be given both")
  void builds() {
    final SkillLineStyle plain = SkillLineStyle.of(UNLIT, LIT);
    assertEquals(new SkillLineStyle(Optional.empty(), UNLIT, LIT, 0), plain);
    assertEquals(
        new SkillLineStyle(Optional.of(EDGE), UNLIT, LIT, 3), plain.withEdge(EDGE).reaching(3));
  }

  @Test
  @DisplayName("A negative reach is refused")
  void refuses() {
    final SkillLineStyle plain = SkillLineStyle.of(UNLIT, LIT);
    assertThrows(IllegalArgumentException.class, () -> plain.reaching(-1));
  }
}
