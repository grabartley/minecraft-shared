package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConnectionsTest {

  private static final Connections VANILLA = Connections.vanilla();

  @Test
  void aFenceConnectsToFencesAndFullBlocks() {
    final Template t = new Template("md", "x", 3, 1, 3);
    t.set(1, 0, 1, "oak_fence");
    t.set(0, 0, 1, "oak_fence");
    t.set(1, 0, 0, "stone");
    t.set(2, 0, 1, "oak_slab");
    VANILLA.connect(t);
    assertEquals(
        "minecraft:oak_fence[east=false,north=true,south=false,west=true]", t.get(1, 0, 1));
  }

  @Test
  void aWallConnectsLowAndStandsUp() {
    final Template t = new Template("md", "x", 2, 1, 1);
    t.set(0, 0, 0, "cobblestone_wall");
    t.set(1, 0, 0, "cobblestone_wall");
    VANILLA.connect(t);
    assertEquals(
        "minecraft:cobblestone_wall[east=low,north=none,south=none,up=true,west=none]",
        t.get(0, 0, 0));
  }

  @Test
  void barsConnectToPanesButNotFences() {
    final Template t = new Template("md", "x", 3, 1, 1);
    t.set(0, 0, 0, "glass_pane");
    t.set(1, 0, 0, "iron_bars");
    t.set(2, 0, 0, "oak_fence");
    VANILLA.connect(t);
    assertEquals(
        "minecraft:iron_bars[east=false,north=false,south=false,west=true]", t.get(1, 0, 0));
  }

  @Test
  void otherBlocksAreLeftAlone() {
    final Template t = new Template("md", "x", 1, 1, 1);
    t.set(0, 0, 0, "oak_planks");
    VANILLA.connect(t);
    assertEquals("minecraft:oak_planks", t.get(0, 0, 0));
  }

  @Test
  void aFenceDoesNotConnectToAPartialBlockTheModNames() {
    final Template t = new Template("md", "x", 2, 1, 1);
    t.set(0, 0, 0, "oak_fence");
    t.set(1, 0, 0, "md:spruce_coffin");
    Connections.withPartialBlocks("coffin").connect(t);
    assertEquals(
        "minecraft:oak_fence[east=false,north=false,south=false,west=false]", t.get(0, 0, 0));
  }

  @ParameterizedTest
  @CsvSource({
    "minecraft:stone, true",
    "minecraft:oak_slab[type=bottom], false",
    "minecraft:air, false",
    "minecraft:snow, false",
    "minecraft:snow_block, true",
    "minecraft:lantern[hanging=true], false",
    "minecraft:jigsaw[orientation=up_north], false",
    "heistcraft:vault_marker[kind=entrance], true",
    "nightborn:spruce_coffin[part=head], true"
  })
  void vanillaKnowsWhichVanillaBlocksAreFullCubes(final String state, final boolean full) {
    assertEquals(full, VANILLA.solidFull(state));
  }

  @ParameterizedTest
  @CsvSource({
    "heistcraft:vault_marker[kind=entrance], false",
    "heistcraft:sealed_door_seed, false",
    "heistcraft:deposit_box[facing=north], false",
    "heistcraft:vault_shutter, false",
    "heistcraft:vault_bricks, true",
    "minecraft:stone, true",
    "minecraft:oak_slab[type=bottom], false"
  })
  void heistcraftPartialBlocksAreNotFullCubes(final String state, final boolean full) {
    assertEquals(
        full,
        Connections.withPartialBlocks("marker", "seed", "deposit_box", "shutter").solidFull(state));
  }

  @ParameterizedTest
  @CsvSource({
    "nightborn:burgundy_velvet_drape[facing=west], false",
    "nightborn:spruce_coffin[part=head], false",
    "nightborn:portrait[facing=east], false",
    "nightborn:gargoyle[facing=south], false",
    "nightborn:ornate_mirror, false",
    "nightborn:blood_pool, false",
    "nightborn:gothic_stone_bricks, true",
    "nightborn:weapon_rack[facing=north], false",
    "minecraft:snow_block, true"
  })
  void nightbornPartialBlocksAreNotFullCubes(final String state, final boolean full) {
    final Connections nightborn =
        Connections.withPartialBlocks(
            "weapon_rack",
            "wanted_poster",
            "trophy_mount",
            "crucifix",
            "portrait",
            "gargoyle",
            "coffin",
            "drape",
            "ornate_",
            "candelabra",
            "chandelier",
            "chalice",
            "blood_",
            "garlic");
    assertEquals(full, nightborn.solidFull(state));
  }

  @ParameterizedTest
  @CsvSource({"md:a.b, false", "md:axb, true"})
  void namePartsMatchLiterallyNotAsPatterns(final String state, final boolean full) {
    assertEquals(full, Connections.withPartialBlocks("a.b").solidFull(state));
  }

  @Test
  void nothingIsAFullCubeWhenThereIsNoState() {
    assertFalse(VANILLA.solidFull(null));
  }

  @ParameterizedTest
  @CsvSource({
    "minecraft:oak_fence, minecraft:oak_fence_gate[facing=north], true",
    "minecraft:oak_fence, minecraft:oak_fence, true",
    "minecraft:oak_fence, minecraft:stone, true",
    "minecraft:oak_fence, minecraft:glass_pane, false",
    "minecraft:glass_pane, minecraft:oak_fence, false",
    "minecraft:glass_pane, minecraft:stone_brick_wall, true",
    "minecraft:stone_brick_wall, minecraft:glass_pane, false",
    "minecraft:stone_brick_wall, minecraft:stone, true",
    "minecraft:oak_fence, minecraft:air, false"
  })
  void connectsByNeighbourKind(final String block, final String neighbour, final boolean on) {
    assertEquals(on, VANILLA.connects(block, neighbour));
  }

  @Test
  void nothingConnectsToAMissingNeighbour() {
    assertFalse(VANILLA.connects("minecraft:oak_fence", null));
  }

  @ParameterizedTest(name = "part \"{0}\"")
  @ValueSource(strings = {"", " "})
  void refusesABlankPartialBlockName(final String part) {
    assertThrows(
        IllegalArgumentException.class, () -> Connections.withPartialBlocks("coffin", part));
  }
}
