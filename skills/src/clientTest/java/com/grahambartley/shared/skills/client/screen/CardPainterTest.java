package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardPainterTest {

  private static final int WIDTH = 427;
  private static final int HEIGHT = 240;

  @Test
  @DisplayName("The card opens to the right, and to the left where the right has no room")
  void sides() {
    final CardPainter.Box right = at(new CardPainter.Anchor(100, 126, 50), 100, 4);
    assertEquals(126 + CardPainter.Box.SIDE_GAP, right.x());
    assertEquals(50, right.y());
    final CardPainter.Box left = at(new CardPainter.Anchor(380, 406, 50), 100, 4);
    assertEquals(380 - CardPainter.Box.SIDE_GAP, left.x() + left.width());
  }

  @Test
  @DisplayName("The card never leaves the screen, wherever the pointer is and however big it is")
  void staysInside() {
    for (int x = 0; x <= WIDTH; x += 7) {
      for (int y = 0; y <= HEIGHT; y += 5) {
        for (final int lines : new int[] {1, 12, 23, 60}) {
          for (final int width : new int[] {20, 200, 600}) {
            final CardPainter.Box box = at(CardPainter.Anchor.mouse(x, y), width, lines);
            assertTrue(box.x() >= 0 && box.y() >= 0);
            assertTrue(box.x() + box.width() * box.scale() <= WIDTH);
            assertTrue(box.y() + box.height() * box.scale() <= HEIGHT);
          }
        }
      }
    }
  }

  @Test
  @DisplayName("A card shrinks only when it is bigger than the screen")
  void scale() {
    assertEquals(1.0F, at(CardPainter.Anchor.mouse(0, 0), 200, 20).scale());
    assertTrue(at(CardPainter.Anchor.mouse(0, 0), 200, 40).scale() < 1.0F);
  }

  @Test
  @DisplayName("Text wraps to fit a narrow screen")
  void wrap() {
    assertEquals(CardPainter.Box.MOST_WRAP, CardPainter.Box.wrapWidth(WIDTH));
    assertTrue(CardPainter.Box.wrapWidth(120) + CardPainter.Box.PAD * 2 < 120);
  }

  @Test
  @DisplayName("Lines below the title stand a little apart from it and end inside the card")
  void lines() {
    final CardPainter.Box box = at(CardPainter.Anchor.mouse(0, 0), 100, 3);
    assertEquals(CardPainter.Box.LINE + CardPainter.Box.TITLE_GAP, box.lineY(1) - box.lineY(0));
    assertEquals(CardPainter.Box.LINE, box.lineY(2) - box.lineY(1));
    assertEquals(box.height() - CardPainter.Box.PAD, box.lineY(2) + CardPainter.Box.LINE - 1);
  }

  private static CardPainter.Box at(
      final CardPainter.Anchor anchor, final int width, final int lines) {
    final List<Integer> widths = Collections.nCopies(lines, width);
    return CardPainter.Box.beside(anchor, widths, 1, WIDTH, HEIGHT);
  }

  @Test
  @DisplayName("The pointer is an anchor with no width, a little above itself")
  void mouse() {
    assertEquals(new CardPainter.Anchor(40, 40, 58), CardPainter.Anchor.mouse(40, 70));
  }
}
