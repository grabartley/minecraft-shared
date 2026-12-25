package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class FittedOverridesTest {

  private static final Identifier GUN = Identifier.of("test", "pistol");
  private static final Identifier BODY = Identifier.of("test", "item/body");
  private static final Identifier STUB = Identifier.of("test", "item/stub");
  private static final Identifier LONG = Identifier.of("test", "item/long");
  private static final Identifier CAMO = Identifier.of("test", "item/camo");

  private static final Identifier EMPTY_GUN = Identifier.of("test", "item/empty_gun");

  private BakedModel bare;

  @BeforeEach
  void bake() {
    final BakedModel empty = new FlatModel(TestSprites.sprite(EMPTY_GUN, 0, 16));
    final BakedModel gun =
        new FlatModel(
            TestSprites.sprite(BODY, 0, 0),
            0.5F,
            false,
            new ModelOverrideList(null, null, List.of()) {
              @Override
              public BakedModel apply(
                  final BakedModel model,
                  final ItemStack stack,
                  final ClientWorld world,
                  final LivingEntity holder,
                  final int seed) {
                return stack.getCount() > 1 ? empty : model;
              }
            });
    final GunModelFiles files =
        new GunModelFiles(
            Map.of(
                GUN,
                new GunModel(
                    Map.of(
                        "barrel",
                        new GunModel.SlotPlace(GunAssembly.MIDDLE, false, Optional.of(STUB))))),
            Map.of(
                Identifier.ofVanilla("stick"),
                new GunModModel(
                    new GunModModel.PartModel(Optional.of(LONG), Optional.of(new Vec3d(0, 0, -3))),
                    Map.of(),
                    Map.of()),
                Identifier.ofVanilla("green_dye"),
                new GunModModel(
                    new GunModModel.PartModel(Optional.empty(), Optional.empty()),
                    Map.of(),
                    Map.of(BODY, CAMO, LONG, CAMO))));
    final Map<Identifier, BakedModel> parts =
        Map.of(
            STUB, new FlatModel(TestSprites.sprite(STUB, 16, 0), 0.0F),
            LONG, new FlatModel(TestSprites.sprite(LONG, 32, 0), -0.5F));
    bare =
        new FittedOverrides(
                GUN, gun, files, parts::get, Map.of(CAMO, TestSprites.sprite(CAMO, 48, 0)))
            .bare();
  }

  private BakedModel drawn(final Map<String, Item> mods) {
    return drawn(bare, mods, 1);
  }

  private BakedModel drawn(final BakedModel model, final Map<String, Item> mods, final int count) {
    final ItemStack gun = new ItemStack(Items.CROSSBOW, count);
    final Map<String, ItemStack> fitted = new HashMap<>();
    mods.forEach((slot, mod) -> fitted.put(slot, new ItemStack(mod)));
    GunComponents.set(gun, GunState.EMPTY.withMods(fitted));
    return bare.getOverrides().apply(model, gun, null, null, 0);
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
  @DisplayName(
      "a gun a mod makes twice as long is half the size in a slot and the same in the hand")
  void longGunInASlot() {
    final ModelTransformation views = drawn(Map.of("barrel", Items.STICK)).getTransformation();
    assertEquals(new Vector3f(0.5F), views.gui.scale);
    assertEquals(new Vector3f(1.0F), views.firstPersonRightHand.scale);
    assertEquals(
        new Vector3f(1.0F), drawn(Map.of("barrel", Items.FLINT)).getTransformation().gui.scale);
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

  @Test
  @DisplayName("a model another mod wrapped around the gun is kept while nothing is fitted")
  void keepsWrapper() {
    final BakedModel wrapper = new FlatModel(TestSprites.sprite(BODY, 0, 0));
    assertSame(wrapper, drawn(wrapper, Map.of(), 1));
  }

  @Test
  @DisplayName("a look the gun's own model picks still gets its parts and mods")
  void ownOverrides() {
    assertEquals(List.of(EMPTY_GUN, STUB), textures(drawn(bare, Map.of(), 2)));
    assertEquals(List.of(EMPTY_GUN, LONG), textures(drawn(bare, Map.of("barrel", Items.STICK), 2)));
  }
}
