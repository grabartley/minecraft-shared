package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PartQuadsTest {

  private static final Identifier STEEL = Identifier.of("test", "item/steel");
  private static final Identifier CAMO = Identifier.of("test", "item/camo");

  @Test
  @DisplayName(
      "moving a quad shifts every corner by the pixels given and leaves the original alone")
  void moved() {
    final BakedQuad quad = TestSprites.quad(TestSprites.sprite(STEEL, 0, 0), 0.5F);
    final BakedQuad moved = PartQuads.moved(quad, new Vec3d(8, -4, 16));
    for (int corner = 0; corner < PartQuads.CORNERS; corner++) {
      assertEquals(1.0F, TestSprites.at(moved, corner, 0));
      assertEquals(0.25F, TestSprites.at(moved, corner, 1));
      assertEquals(1.5F, TestSprites.at(moved, corner, 2));
      assertEquals(0.5F, TestSprites.at(quad, corner, 0));
    }
  }

  @Test
  @DisplayName("a swapped texture covers the quad just as the old one did")
  void retextured() {
    final Sprite camo = TestSprites.sprite(CAMO, 32, 16);
    final BakedQuad quad = TestSprites.quad(TestSprites.sprite(STEEL, 0, 0), 0.5F);
    final BakedQuad swapped = PartQuads.retextured(quad, Map.of(STEEL, camo));
    assertSame(camo, swapped.getSprite());
    assertEquals(0.5F, TestSprites.at(swapped, 0, PartQuads.U));
    assertEquals(0.75F, TestSprites.at(swapped, 3, PartQuads.U));
    assertEquals(0.25F, TestSprites.at(swapped, 0, PartQuads.V));
    assertEquals(0.5F, TestSprites.at(swapped, 3, PartQuads.V));
  }

  @Test
  @DisplayName("a quad whose texture is not swapped stays as it was")
  void untouched() {
    final BakedQuad quad = TestSprites.quad(TestSprites.sprite(STEEL, 0, 0), 0.5F);
    assertSame(quad, PartQuads.retextured(quad, Map.of()));
  }
}
