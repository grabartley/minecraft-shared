package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModelSkinsTest {

  private static final Identifier BASE =
      Identifier.ofVanilla("textures/entity/villager/villager.png");
  private static final ModelSkins.Skin TYPE =
      new ModelSkins.Skin(Identifier.ofVanilla("textures/entity/villager/type/plains.png"), -1);
  private static final ModelSkins.Skin DYED =
      new ModelSkins.Skin(Identifier.ofVanilla("textures/entity/wolf/wolf_collar.png"), 0xFF3366AA);

  @Test
  @DisplayName("the mob's own texture is drawn first, untinted, then its layers in drawn order")
  void over() {
    assertEquals(
        List.of(new ModelSkins.Skin(BASE, -1), TYPE, DYED),
        ModelSkins.over(BASE, List.of(TYPE, DYED)));
  }

  @Test
  @DisplayName("a mob with no layers drawn on its model is drawn with its own texture alone")
  void noLayers() {
    assertEquals(List.of(new ModelSkins.Skin(BASE, -1)), ModelSkins.over(BASE, List.of()));
  }
}
