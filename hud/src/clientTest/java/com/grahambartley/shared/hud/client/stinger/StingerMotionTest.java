package com.grahambartley.shared.hud.client.stinger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.hud.client.api.FilmStrip;
import com.grahambartley.shared.hud.client.api.Ribbon;
import com.grahambartley.shared.hud.client.api.Stinger;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StingerMotionTest {

  private static final double CLOSE = 1.0e-9;
  private static final Ribbon RIBBON =
      new Ribbon(Identifier.of("test", "ribbon"), Text.literal("You win"), 0xFFFFFF, 1.1);

  private static StingerMotion at(final double seconds) {
    return new StingerMotion(Stinger.lasting(3.0).withItems(List.of(), 2.0), seconds);
  }

  @ParameterizedTest
  @CsvSource({"0.39, false", "0.4, true", "2.09, true", "2.1, false", "2.9, false"})
  void aLayerShowsFromItsStartUntilItsEnd(final double seconds, final boolean shown) {
    final FilmStrip strip = FilmStrip.once(Identifier.of("test", "star"), 48, 16);
    assertEquals(shown, at(seconds).shows(new Stinger.Layer(strip, 0.4, 2.1)));
  }

  @ParameterizedTest
  @CsvSource({"0.0, 0.0", "1.1, 0.0", "1.25, 0.875", "1.41, 1.0", "2.9, 1.0"})
  void theRibbonOpensIn300MillisecondsAndStaysOpen(final double seconds, final double open) {
    assertEquals(open, at(seconds).ribbonOpen(RIBBON), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({"1.1, 0.0", "1.2, 0.0", "1.25, 0.375", "1.41, 1.0", "2.8, 0.5", "3.0, 0.0"})
  void theTextComesInOnceTheRibbonIsNearlyOpenAndFadesWithIt(
      final double seconds, final double opacity) {
    assertEquals(opacity, at(seconds).textOpacity(RIBBON), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({"0.0, 1.0", "2.59, 1.0", "2.8, 0.5", "3.0, 0.0"})
  void everythingIsSolidUntilTheLast400Milliseconds(final double seconds, final double opacity) {
    assertEquals(opacity, at(seconds).opacity(), CLOSE);
  }

  @ParameterizedTest
  @CsvSource({"1.0, 0.0", "2.0, 0.0", "2.26, 1.0", "2.5, 1.0", "2.8, 0.5", "3.0, 0.0"})
  void itemsGrowToTheirSizeAndShrinkAtTheEnd(final double seconds, final double scale) {
    assertEquals(scale, at(seconds).itemScale(), CLOSE);
  }

  @Test
  void itemsPopPastTheirSizeOnTheWayIn() {
    assertTrue(at(2.15).itemScale() > 1.0);
  }
}
