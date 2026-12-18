package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkinFramesTest {

  private static final ModelSkins.Skin TYPE =
      new ModelSkins.Skin(Identifier.ofVanilla("textures/entity/villager/type/plains.png"), -1);
  private static final ModelSkins.Skin JOB =
      new ModelSkins.Skin(
          Identifier.ofVanilla("textures/entity/villager/profession/farmer.png"), -1);

  @Test
  @DisplayName("the layers drawn over a frame are read back once the next frame begins")
  void lastFrame() {
    final Object model = new Object();
    final SkinFrames frames = new SkinFrames();
    frames.begin(model);
    frames.add(model, TYPE);
    frames.add(model, JOB);
    assertEquals(List.of(), frames.drawn());
    frames.begin(model);
    assertEquals(List.of(TYPE, JOB), frames.drawn());
    frames.add(model, TYPE);
    assertEquals(List.of(TYPE, JOB), frames.drawn());
    frames.begin(model);
    assertEquals(List.of(TYPE), frames.drawn());
  }

  @Test
  @DisplayName("a layer drawn with another model is not one of this model's layers")
  void otherModel() {
    final Object model = new Object();
    final SkinFrames frames = new SkinFrames();
    frames.begin(model);
    frames.add(new Object(), TYPE);
    frames.add(model, JOB);
    frames.begin(model);
    assertEquals(List.of(JOB), frames.drawn());
  }

  @Test
  @DisplayName("a frame drawn with a new model forgets the old model's layers")
  void newModel() {
    final Object adult = new Object();
    final SkinFrames frames = new SkinFrames();
    frames.begin(adult);
    frames.add(adult, TYPE);
    frames.begin(new Object());
    assertEquals(List.of(), frames.drawn());
  }

  @Test
  @DisplayName("nothing is kept before the first frame begins")
  void beforeFirstFrame() {
    final SkinFrames frames = new SkinFrames();
    frames.add(null, TYPE);
    frames.begin(new Object());
    assertEquals(List.of(), frames.drawn());
  }
}
