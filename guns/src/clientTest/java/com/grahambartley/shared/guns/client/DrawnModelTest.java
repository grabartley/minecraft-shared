package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import java.util.Optional;
import net.minecraft.client.render.model.BakedModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DrawnModelTest {

  private final BakedModel gun = mock(BakedModel.class);
  private final BakedModel other = mock(BakedModel.class);

  @BeforeEach
  void forget() {
    DrawnModel.take();
  }

  @Test
  @DisplayName("the first model drawn after a watch is the held one, whatever it draws inside")
  void first() {
    DrawnModel.watch();
    DrawnModel.draws(gun);
    DrawnModel.draws(other);
    assertEquals(Optional.of(gun), DrawnModel.take());
    assertEquals(Optional.empty(), DrawnModel.take());
  }

  @Test
  @DisplayName("a model drawn with no watch, such as an item on the ground, is not kept")
  void unwatched() {
    DrawnModel.draws(other);
    assertEquals(Optional.empty(), DrawnModel.take());
  }

  @Test
  @DisplayName("a held item that draws nothing does not pass its watch on")
  void nothingDrawn() {
    DrawnModel.watch();
    assertEquals(Optional.empty(), DrawnModel.take());
    DrawnModel.draws(other);
    assertEquals(Optional.empty(), DrawnModel.take());
  }
}
