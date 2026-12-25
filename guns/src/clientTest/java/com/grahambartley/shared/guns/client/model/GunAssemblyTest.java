package com.grahambartley.shared.guns.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunAssemblyTest {

  private static final Identifier GUN = Identifier.of("test", "pistol");
  private static final Identifier SHORT = Identifier.of("test", "item/short_barrel");
  private static final Identifier LONG = Identifier.of("test", "item/long_barrel");
  private static final Identifier SUPPRESSOR = Identifier.of("test", "item/suppressor");
  private static final Identifier STEEL = Identifier.of("test", "item/steel");
  private static final Identifier CAMO = Identifier.of("test", "item/camo");
  private static final Identifier GOLD = Identifier.of("test", "item/gold");
  private static final GunModel MODEL =
      new GunModel(
          Map.of(
              "barrel", new GunModel.SlotPlace(new Vec3d(8, 10, 4), false, Optional.of(SHORT)),
              "muzzle", new GunModel.SlotPlace(new Vec3d(8, 10, 1), true, Optional.empty())));

  private static GunModModel part(final Identifier model, final Vec3d movesMuzzle) {
    return new GunModModel(
        new GunModModel.PartModel(Optional.of(model), Optional.of(movesMuzzle)),
        Map.of(),
        Map.of());
  }

  private static GunModModel finish(final Identifier texture) {
    return new GunModModel(
        new GunModModel.PartModel(Optional.empty(), Optional.empty()),
        Map.of(),
        Map.of(STEEL, texture));
  }

  @Test
  @DisplayName("a gun with nothing fitted draws the standard parts of its slots")
  void bare() {
    final GunAssembly bare = GunAssembly.of(GUN, MODEL, Map.of());
    assertEquals(List.of(new GunAssembly.Part(SHORT, new Vec3d(0, 2, -4), true)), bare.parts());
    assertEquals(Vec3d.ZERO, bare.muzzleMove());
  }

  @Test
  @DisplayName("a fitted part takes the standard part's place, and the muzzle moves with it")
  void longBarrelAndSuppressor() {
    final GunAssembly fitted =
        GunAssembly.of(
            GUN,
            MODEL,
            Map.of(
                "barrel", part(LONG, new Vec3d(0, 0, -3)),
                "muzzle", part(SUPPRESSOR, new Vec3d(0, 0, -5))));
    assertEquals(
        List.of(
            new GunAssembly.Part(LONG, new Vec3d(0, 2, -4), false),
            new GunAssembly.Part(SUPPRESSOR, new Vec3d(0, 2, -10), false)),
        fitted.parts());
    assertEquals(new Vec3d(0, 0, -8), fitted.muzzleMove());
  }

  @Test
  @DisplayName("a mod with its own part for a gun uses that part on it")
  void partForOneGun() {
    final GunModModel barrel =
        new GunModModel(
            new GunModModel.PartModel(Optional.of(SUPPRESSOR), Optional.empty()),
            Map.of(
                GUN,
                new GunModModel.PartModel(Optional.of(LONG), Optional.of(new Vec3d(0, 0, -2)))),
            Map.of());
    final GunAssembly fitted = GunAssembly.of(GUN, MODEL, Map.of("barrel", barrel));
    assertEquals(LONG, fitted.parts().getFirst().model());
    assertEquals(new Vec3d(0, 0, -2), fitted.muzzleMove());
  }

  @Test
  @DisplayName("a mod in a slot the gun's model has no place for draws nothing")
  void noPlace() {
    final GunAssembly fitted =
        GunAssembly.of(GUN, MODEL, Map.of("stock", part(LONG, new Vec3d(0, 0, -3))));
    assertEquals(List.of(new GunAssembly.Part(SHORT, new Vec3d(0, 2, -4), true)), fitted.parts());
    assertEquals(Vec3d.ZERO, fitted.muzzleMove());
  }

  @Test
  @DisplayName("a texture two mods swap goes to the slot that sorts last")
  void lastSwapWins() {
    assertEquals(
        Map.of(STEEL, GOLD),
        GunAssembly.of(GUN, MODEL, Map.of("gilding", finish(GOLD), "finish", finish(CAMO)))
            .textures());
  }
}
