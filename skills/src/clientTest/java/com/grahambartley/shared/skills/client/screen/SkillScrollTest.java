package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillScrollTest {

  private static final float LONG = 100.0F;

  private final SkillScroll scroll = new SkillScroll();

  @Test
  @DisplayName("Scrolling glides toward its goal and then rests on it")
  void glides() {
    scroll.by(80, 200);
    assertEquals(0, scroll.shown());
    assertEquals(80, scroll.heading());
    scroll.step(0.6F);
    assertEquals(40, scroll.shown());
    scroll.step(LONG);
    assertEquals(80, scroll.shown());
  }

  @Test
  @DisplayName("Scrolling stops at the top and at the end")
  void stops() {
    scroll.by(500, 200);
    scroll.step(LONG);
    assertEquals(200, scroll.shown());
    scroll.by(-900, 200);
    scroll.step(LONG);
    assertEquals(0, scroll.shown());
  }

  @Test
  @DisplayName("A jump shows its goal at once")
  void jumps() {
    scroll.jump(70, 200);
    assertEquals(70, scroll.shown());
  }

  @Test
  @DisplayName("A shorter tree pulls the scroll back to its end")
  void fits() {
    scroll.jump(150, 200);
    scroll.fit(60);
    assertEquals(60, scroll.shown());
  }

  @Test
  @DisplayName("A part above or below the view is brought into it and one in view moves nothing")
  void reveals() {
    scroll.jump(50, 300);
    scroll.reveal(60, 90, 100, 300);
    scroll.step(LONG);
    assertEquals(50, scroll.shown());
    scroll.reveal(180, 210, 100, 300);
    scroll.step(LONG);
    assertEquals(110, scroll.shown());
    scroll.reveal(20, 50, 100, 300);
    scroll.step(LONG);
    assertEquals(20, scroll.shown());
    scroll.reveal(-8, 30, 100, 300);
    scroll.step(LONG);
    assertEquals(0, scroll.shown());
  }
}
