package com.grahambartley.shared.hud.client.api;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FilmStripTest {

  private static final Identifier TEXTURE = Identifier.of("test", "textures/gui/star.png");

  private final DrawContext context = mock(DrawContext.class);

  @ParameterizedTest
  @CsvSource({"0.0, 0, 0", "0.09, 0, 0", "0.1, 1, 1", "0.3, 3, 3", "0.5, 3, 1", "9.0, 3, 2"})
  void tenFramesPassASecondThenTheLastIsHeldOrTheStripStartsAgain(
      final double seconds, final int held, final int looped) {
    FilmStrip.once(TEXTURE, 48, 4).draw(context, 100, 33, seconds);
    verify(context).drawTexture(TEXTURE, 76, 9, 0.0F, held * 48.0F, 48, 48, 48, 192);
    FilmStrip.looping(TEXTURE, 16, 4).draw(context, 100, 33, seconds);
    verify(context).drawTexture(TEXTURE, 92, 25, 0.0F, looped * 16.0F, 16, 16, 16, 64);
  }

  @Test
  void aFrameIsNotLateWhenTheSecondsAreRoundedDown() {
    FilmStrip.once(TEXTURE, 16, 9).draw(context, 8, 8, 2.4 - 2.1);
    verify(context).drawTexture(TEXTURE, 0, 0, 0.0F, 48.0F, 16, 16, 16, 144);
  }

  @Test
  void nothingIsDrawnBeforeTheStart() {
    FilmStrip.once(TEXTURE, 48, 4).draw(context, 100, 33, -0.01);
    verifyNoInteractions(context);
  }

  @Test
  void aStripNeedsAFrameAndASize() {
    assertThrows(IllegalArgumentException.class, () -> FilmStrip.once(TEXTURE, 48, 0));
    assertThrows(IllegalArgumentException.class, () -> FilmStrip.looping(TEXTURE, 0, 4));
  }
}
