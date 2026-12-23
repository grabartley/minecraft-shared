package com.grahambartley.shared.journal.client.page;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.journal.client.api.PlateStyle;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlateStylesTest {

  private static final Identifier BLUEPRINTS = Identifier.of("plate_styles_test", "blueprints");
  private static final Identifier SKETCHES = Identifier.of("plate_styles_test", "sketches");

  @Test
  @DisplayName("each book keeps the plate style set for it")
  void perBook() {
    final PlateStyle blueprint = PlateStyle.ink(0xE8F0FF).onPaper(0x1F3F77);
    final PlateStyle sketch = PlateStyle.ink(0x3A2614);
    PlateStyles.set(BLUEPRINTS, blueprint);
    PlateStyles.set(SKETCHES, sketch);
    assertEquals(blueprint, PlateStyles.of(BLUEPRINTS));
    assertEquals(sketch, PlateStyles.of(SKETCHES));
  }

  @Test
  @DisplayName("a book with no style, or no open book, shows the art as drawn")
  void unset() {
    assertEquals(
        PlateStyle.AS_DRAWN, PlateStyles.of(Identifier.of("plate_styles_test", "never_set")));
    assertEquals(PlateStyle.AS_DRAWN, PlateStyles.of(null));
  }
}
