package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class AssembledGunModelTest {

  private static final Identifier STEEL = Identifier.of("test", "item/steel");
  private static final Identifier CAMO = Identifier.of("test", "item/camo");
  private static final Identifier STOCK = Identifier.of("test", "item/stock");
  private static final Identifier SCOPE = Identifier.of("test", "item/scope");
  private static final Vec3d MUZZLE = new Vec3d(0, 0, -4);

  private final BakedModel gun = new FlatModel(TestSprites.sprite(STEEL, 0, 0));
  private final AssembledGunModel assembled =
      new AssembledGunModel(
          gun,
          new GunAssembly(
              List.of(
                  new GunAssembly.Part(STOCK, new Vec3d(0, 0, 8), true),
                  new GunAssembly.Part(SCOPE, new Vec3d(0, 4, 0), false)),
              Map.of(STEEL, CAMO),
              MUZZLE),
          part -> gun,
          Map.of(CAMO, TestSprites.sprite(CAMO, 16, 0)),
          ModelOverrideList.EMPTY,
          null);

  private List<BakedQuad> quads(final Direction side) {
    return assembled.getQuads(null, side, Random.create(0L));
  }

  @Test
  @DisplayName("a finish swaps the textures of the gun and its standard parts, not of a fitted mod")
  void textures() {
    assertEquals(
        List.of(CAMO, CAMO, STEEL),
        quads(null).stream().map(quad -> quad.getSprite().getContents().getId()).toList());
  }

  @Test
  @DisplayName("each part is drawn moved to its slot")
  void places() {
    assertEquals(0.5F, TestSprites.at(quads(null).get(0), 0, 2));
    assertEquals(1.0F, TestSprites.at(quads(null).get(1), 0, 2));
    assertEquals(0.75F, TestSprites.at(quads(null).get(2), 0, 1));
  }

  @Test
  @DisplayName("a side none of its models draw on is empty")
  void sides() {
    assertEquals(List.of(), quads(Direction.UP));
  }

  @Test
  @DisplayName("it says how far its muzzle moved, and any other model says it did not")
  void muzzle() {
    assertEquals(MUZZLE, AssembledGunModel.muzzleMove(assembled));
    assertEquals(Vec3d.ZERO, AssembledGunModel.muzzleMove(gun));
  }

  @Test
  @DisplayName("a gun in its standard form is held and shown as its own model says")
  void views() {
    assertSame(gun.getTransformation(), assembled.getTransformation());
  }

  @Test
  @DisplayName("a gun drawn by code shows no parts, so a long one does not shrink it")
  void drawnByCode() {
    final BakedModel coded =
        new FlatModel(TestSprites.sprite(STEEL, 0, 0), 0.5F, true, ModelOverrideList.EMPTY);
    final AssembledGunModel fitted =
        new AssembledGunModel(
            coded,
            new GunAssembly(
                List.of(new GunAssembly.Part(SCOPE, new Vec3d(0, 40, 0), false)),
                Map.of(),
                Vec3d.ZERO),
            part -> gun,
            Map.of(),
            ModelOverrideList.EMPTY,
            assembled);
    assertSame(coded.getTransformation(), fitted.getTransformation());
  }
}
