package com.grahambartley.shared.hud.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.client.gui.DrawContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FillRingTest {

  private static final int FILL = 0xFF00FF00;
  private static final int TRACK = 0xFF0000FF;
  private static final int EDGE = 0xFF000000;
  private static final FillRing RING = new FillRing(10, 3, FILL, TRACK, EDGE);

  private static final int INDICATOR_WIDTH = 16;
  private static final int INDICATOR_HEIGHT = 7;

  private final DrawContext context = mock(DrawContext.class);

  @BeforeEach
  void runWhatIsDrawn() {
    doAnswer(
            call -> {
              call.<Runnable>getArgument(0).run();
              return null;
            })
        .when(context)
        .draw(any(Runnable.class));
  }

  @Test
  void anEmptyRingDrawsItsTrackAndEdgeOnly() {
    RING.draw(context, 100, 50, 0.0F);
    verify(context, never()).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(FILL));
    verify(context, atLeastOnce()).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(TRACK));
    verify(context, atLeastOnce()).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(EDGE));
  }

  @Test
  void aFullRingDrawsNoTrack() {
    RING.draw(context, 100, 50, 1.0F);
    verify(context, never()).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(TRACK));
    verify(context, atLeastOnce()).fill(anyInt(), anyInt(), anyInt(), anyInt(), eq(FILL));
  }

  @Test
  void itIsCentredOnThePixelItIsGiven() {
    RING.draw(context, 100, 50, 0.0F);
    assertSpans(100 - 11, 100 + 11, 50 - 11, 50 + 11);
  }

  @Test
  void itIsCentredOnTheVanillaCrosshair() {
    when(context.getScaledWindowWidth()).thenReturn(427);
    when(context.getScaledWindowHeight()).thenReturn(240);
    RING.drawRoundCrosshair(context, 0.0F);
    assertSpans(213 - 11, 213 + 11, 119 - 11, 119 + 11);
  }

  @Test
  void withFillChangesOnlyTheFill() {
    assertEquals(new FillRing(10, 3, 0xFFFF0000, TRACK, EDGE), RING.withFill(0xFFFF0000));
  }

  @Test
  void theCrosshairRingIsClearOfTheVanillaAttackIndicator() {
    when(context.getScaledWindowWidth()).thenReturn(427);
    when(context.getScaledWindowHeight()).thenReturn(240);
    final int left = 427 / 2 - 8;
    final int top = 240 / 2 - 7 + 16;
    FillRing.CROSSHAIR.drawRoundCrosshair(context, 1.0F);
    final ArgumentCaptor<Integer> fromX = ArgumentCaptor.forClass(Integer.class);
    final ArgumentCaptor<Integer> fromY = ArgumentCaptor.forClass(Integer.class);
    final ArgumentCaptor<Integer> toX = ArgumentCaptor.forClass(Integer.class);
    verify(context, atLeastOnce())
        .fill(fromX.capture(), fromY.capture(), toX.capture(), anyInt(), anyInt());
    for (int i = 0; i < fromX.getAllValues().size(); i++) {
      final boolean sameRow =
          fromY.getAllValues().get(i) >= top
              && fromY.getAllValues().get(i) < top + INDICATOR_HEIGHT;
      final boolean sameColumns =
          fromX.getAllValues().get(i) < left + INDICATOR_WIDTH && toX.getAllValues().get(i) > left;
      assertFalse(sameRow && sameColumns, "row " + fromY.getAllValues().get(i));
    }
  }

  @Test
  void theWholeRingIsOneDraw() {
    RING.draw(context, 100, 50, 0.4F);
    verify(context, times(1)).draw(any(Runnable.class));
  }

  @Test
  void aRingThickerThanItsRadiusIsRefused() {
    assertThrows(IllegalArgumentException.class, () -> new FillRing(2, 3, FILL, TRACK, EDGE));
    assertThrows(IllegalArgumentException.class, () -> new FillRing(5, 0, FILL, TRACK, EDGE));
  }

  private void assertSpans(final int left, final int right, final int top, final int bottom) {
    final ArgumentCaptor<Integer> fromX = ArgumentCaptor.forClass(Integer.class);
    final ArgumentCaptor<Integer> fromY = ArgumentCaptor.forClass(Integer.class);
    final ArgumentCaptor<Integer> toX = ArgumentCaptor.forClass(Integer.class);
    final ArgumentCaptor<Integer> toY = ArgumentCaptor.forClass(Integer.class);
    verify(context, atLeastOnce())
        .fill(fromX.capture(), fromY.capture(), toX.capture(), toY.capture(), anyInt());
    assertEquals(left, fromX.getAllValues().stream().mapToInt(Integer::intValue).min().orElse(0));
    assertEquals(
        right + 1, toX.getAllValues().stream().mapToInt(Integer::intValue).max().orElse(0));
    assertEquals(top, fromY.getAllValues().stream().mapToInt(Integer::intValue).min().orElse(0));
    assertEquals(
        bottom + 1, toY.getAllValues().stream().mapToInt(Integer::intValue).max().orElse(0));
  }
}
