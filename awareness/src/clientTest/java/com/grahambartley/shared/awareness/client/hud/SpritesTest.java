package com.grahambartley.shared.awareness.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class SpritesTest {

  @Test
  void chevronsAreDrawnAtTheSizeOfTheirFiles() throws IOException {
    for (final Identifier chevron : List.of(Sprites.CHEVRON_UP, Sprites.CHEVRON_DOWN)) {
      final String file =
          "/assets/%s/textures/gui/sprites/%s.png"
              .formatted(chevron.getNamespace(), chevron.getPath());
      try (InputStream stream = SpritesTest.class.getResourceAsStream(file)) {
        assertNotNull(stream, "Missing " + file);
        final BufferedImage image = ImageIO.read(stream);
        assertEquals(Sprites.CHEVRON_WIDTH, image.getWidth(), file);
        assertEquals(Sprites.CHEVRON_HEIGHT, image.getHeight(), file);
      }
    }
  }
}
