package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class FittedOverridesTest {

  private record Flat(Sprite sprite) implements BakedModel {

    @Override
    public List<BakedQuad> getQuads(
        final BlockState state, final Direction side, final Random random) {
      return side == null ? List.of(TestSprites.quad(sprite, 0.5F)) : List.of();
    }

    @Override
    public boolean useAmbientOcclusion() {
      return false;
    }

    @Override
    public boolean hasDepth() {
      return true;
    }

    @Override
    public boolean isSideLit() {
      return true;
    }

    @Override
    public boolean isBuiltin() {
      return false;
    }

    @Override
    public Sprite getParticleSprite() {
      return sprite;
    }

    @Override
    public ModelTransformation getTransformation() {
      return ModelTransformation.NONE;
    }

    @Override
    public ModelOverrideList getOverrides() {
      return ModelOverrideList.EMPTY;
    }
  }

  private static final Identifier GUN = Identifier.of("test", "pistol");
  private static final Identifier BODY = Identifier.of("test", "item/body");
  private static final Identifier STUB = Identifier.of("test", "item/stub");
  private static final Identifier LONG = Identifier.of("test", "item/long");
  private static final Identifier CAMO = Identifier.of("test", "item/camo");

  private BakedModel bare;

  @BeforeEach
  void bake() {
    final GunModelFiles files =
        new GunModelFiles(
            Map.of(
                GUN,
                new GunModel(
                    Map.of("barrel", new SlotPlace(GunAssembly.MIDDLE, false, Optional.of(STUB))))),
            Map.of(
                Identifier.ofVanilla("stick"),
                new GunModModel(
                    new PartModel(Optional.of(LONG), new Vec3d(0, 0, -3)), Map.of(), Map.of()),
                Identifier.ofVanilla("green_dye"),
                new GunModModel(
                    new PartModel(Optional.empty(), Vec3d.ZERO),
                    Map.of(),
                    Map.of(BODY, CAMO, LONG, CAMO))));
    final Map<Identifier, BakedModel> parts =
        Map.of(
            STUB, new Flat(TestSprites.sprite(STUB, 16, 0)),
            LONG, new Flat(TestSprites.sprite(LONG, 32, 0)));
    bare =
        new FittedOverrides(
                GUN,
                new Flat(TestSprites.sprite(BODY, 0, 0)),
                files,
                parts::get,
                Map.of(CAMO, TestSprites.sprite(CAMO, 48, 0)))
            .bare();
  }

  private BakedModel drawn(final Map<String, Item> mods) {
    final ItemStack gun = new ItemStack(Items.CROSSBOW);
    final Map<String, ItemStack> fitted = new HashMap<>();
    mods.forEach((slot, mod) -> fitted.put(slot, new ItemStack(mod)));
    GunComponents.set(gun, GunState.EMPTY.withMods(fitted));
    return bare.getOverrides().apply(bare, gun, null, null, 0);
  }

  private static List<Identifier> textures(final BakedModel model) {
    return model.getQuads(null, null, Random.create(0L)).stream()
        .map(quad -> quad.getSprite().getContents().getId())
        .toList();
  }

  @Test
  @DisplayName("a gun with nothing fitted is drawn with its standard part")
  void nothingFitted() {
    assertEquals(List.of(BODY, STUB), textures(drawn(Map.of())));
    assertEquals(List.of(BODY, STUB), textures(bare));
  }

  @Test
  @DisplayName("a fitted mod is drawn on the gun and moves its muzzle")
  void fitted() {
    final BakedModel gun = drawn(Map.of("barrel", Items.STICK));
    assertEquals(List.of(BODY, LONG), textures(gun));
    assertEquals(new Vec3d(0, 0, -3), AssembledGunModel.muzzleMove(gun));
  }

  @Test
  @DisplayName("a finish recolours the gun but not the mods fitted to it")
  void finish() {
    assertEquals(
        List.of(CAMO, LONG),
        textures(drawn(Map.of("barrel", Items.STICK, "finish", Items.GREEN_DYE))));
  }

  @Test
  @DisplayName("a mod with no model file leaves the gun as it was")
  void noModel() {
    assertEquals(List.of(BODY, STUB), textures(drawn(Map.of("barrel", Items.FLINT))));
  }

  @Test
  @DisplayName("the same mods give the same model each time, so it is put together once")
  void reused() {
    assertSame(drawn(Map.of("barrel", Items.STICK)), drawn(Map.of("barrel", Items.STICK)));
  }
}
