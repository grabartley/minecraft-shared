package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TemplateTest {

  private final Template t = new Template("md", "vault/test/piece", 6, 6, 6);

  @Test
  void knowsItsPathAndId() {
    assertEquals("vault/test/piece", t.path());
    assertEquals("md:vault/test/piece", t.id());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "md:x"})
  void refusesANamespaceThatIsEmptyOrHasAColon(final String namespace) {
    assertThrows(IllegalArgumentException.class, () -> new Template(namespace, "p", 1, 1, 1));
  }

  @ParameterizedTest
  @CsvSource({"room, md:room", "md:room, md:room", "minecraft:empty, minecraft:empty"})
  void qualifyAddsItsNamespaceOnlyWhenMissing(final String id, final String qualified) {
    assertEquals(qualified, t.qualify(id));
  }

  @ParameterizedTest
  @CsvSource({
    "0, 0, 0, true",
    "5, 5, 5, true",
    "6, 0, 0, false",
    "0, -1, 0, false",
    "0, 0, 6, false"
  })
  void knowsWhatIsInside(final int x, final int y, final int z, final boolean inside) {
    assertEquals(inside, t.inside(x, y, z));
  }

  @Test
  void resizeChangesWhatIsInside() {
    t.resize(6, 6, 8);
    assertTrue(t.inside(0, 0, 7));
    assertEquals(8, t.sizeZ());
  }

  @Test
  void setRefusesACellOutsideTheTemplate() {
    assertThrows(IllegalArgumentException.class, () -> t.set(6, 0, 0, "stone"));
  }

  @Test
  void setAddsTheNamespaceAndKeepsBlockData() {
    t.set(1, 1, 1, "barrel", Nbt.compound("id", "minecraft:barrel"));
    assertEquals("minecraft:barrel", t.get(1, 1, 1));
    assertEquals(Nbt.compound("id", "minecraft:barrel"), t.blockData().get(new Pos(1, 1, 1)));
  }

  @Test
  void settingWithoutDataOrWithEmptyDataDropsOldData() {
    t.set(1, 1, 1, "barrel", Nbt.compound("id", "minecraft:barrel"));
    t.set(1, 1, 1, "barrel", Nbt.compound());
    assertNull(t.blockData().get(new Pos(1, 1, 1)));
    t.set(2, 2, 2, "barrel", Nbt.compound("id", "minecraft:barrel"));
    t.set(2, 2, 2, "stone");
    assertNull(t.blockData().get(new Pos(2, 2, 2)));
  }

  @Test
  void fillCoversTheBoxWhicheverWayRoundItsCornersAre() {
    t.fill(2, 0, 2, 0, 1, 0, "stone");
    assertEquals(18, t.cells().size());
    assertEquals("minecraft:stone", t.get(0, 1, 2));
  }

  @Test
  void airFillsTheBoxWithAir() {
    t.air(0, 0, 0, 1, 0, 0);
    assertEquals("minecraft:air", t.get(1, 0, 0));
    assertEquals(2, t.cells().size());
  }

  @Test
  void clearFromFillsUnsetCellsAboveTheTallestBlockWithAir() {
    t.set(0, 2, 0, "stone");
    t.clearFrom(1);
    assertNull(t.get(0, 1, 0));
    assertEquals("minecraft:stone", t.get(0, 2, 0));
    assertEquals("minecraft:air", t.get(0, 3, 0));
    assertEquals("minecraft:air", t.get(1, 1, 0));
  }

  @Test
  void clearFromKeepsCellsAlreadySet() {
    t.set(0, 4, 0, "glass");
    t.set(0, 2, 0, "stone");
    t.clearFrom(0);
    assertEquals("minecraft:glass", t.get(0, 4, 0));
    assertEquals("minecraft:air", t.get(0, 5, 0));
  }

  @Test
  void carveFillsEveryUnsetCellInTheBandWithAir() {
    t.set(1, 2, 1, "stone");
    t.carve(1, 2);
    assertNull(t.get(0, 0, 0));
    assertEquals("minecraft:air", t.get(0, 1, 0));
    assertEquals("minecraft:air", t.get(0, 2, 0));
    assertEquals("minecraft:stone", t.get(1, 2, 1));
    assertNull(t.get(0, 3, 0));
  }

  @Test
  void shellHollowsTheBoxAndLaysFloorAndCeiling() {
    t.shell(0, 0, 0, 4, 4, 4, "stone", "oak_planks", "glass");
    assertEquals("minecraft:stone", t.get(0, 2, 2));
    assertEquals("minecraft:air", t.get(2, 2, 2));
    assertEquals("minecraft:oak_planks", t.get(2, 0, 2));
    assertEquals("minecraft:glass", t.get(2, 4, 2));
    assertEquals("minecraft:stone", t.get(0, 0, 0));
  }

  @Test
  void shellWithoutFloorOrCeilingLeavesThemAsWall() {
    t.shell(0, 0, 0, 4, 4, 4, "stone", null, null);
    assertEquals("minecraft:stone", t.get(2, 0, 2));
    assertEquals("minecraft:stone", t.get(2, 4, 2));
  }

  @Test
  void jigsawWritesItsBlockDataAndRemembersItself() {
    t.jigsaw(1, 0, 1, "down", "a", "b");
    assertEquals("minecraft:jigsaw[orientation=down_north]", t.get(1, 0, 1));
    final Map<String, Object> data = t.blockData().get(new Pos(1, 0, 1));
    assertEquals(
        List.of(
            "id",
            "name",
            "target",
            "pool",
            "joint",
            "final_state",
            "placement_priority",
            "selection_priority"),
        List.copyOf(data.keySet()));
    assertEquals("minecraft:jigsaw", data.get("id"));
    assertEquals("md:a", data.get("name"));
    assertEquals("md:b", data.get("target"));
    assertEquals("minecraft:empty", data.get("pool"));
    assertEquals("aligned", data.get("joint"));
    assertEquals("minecraft:air", data.get("final_state"));
    assertEquals(0, data.get("placement_priority"));
    assertEquals(
        List.of(
            new Jigsaw(
                new Pos(1, 0, 1),
                "down",
                "north",
                "md:a",
                "md:b",
                "minecraft:empty",
                "minecraft:air",
                "aligned",
                0)),
        t.jigsaws());
  }

  @ParameterizedTest(name = "facing {0}, top {1}, joint {3}, pool {2}")
  @CsvSource({
    "east, north, md:pool_a, md:pool_a, rollable, 2, east_up",
    "up, north, other:pool_b, other:pool_b, aligned, 0, up_north",
    "down, west, pool_c, md:pool_c, aligned, 1, down_west"
  })
  void aJigsawCarriesItsWholeConnection(
      final String facing,
      final String top,
      final String pool,
      final String savedPool,
      final String joint,
      final int priority,
      final String orientation) {
    t.jigsaw(0, 0, 0, facing, "md:here", "other:there", pool, "stone", joint, top, priority);
    assertEquals("minecraft:jigsaw[orientation=" + orientation + "]", t.get(0, 0, 0));
    final Map<String, Object> data = t.blockData().get(new Pos(0, 0, 0));
    assertEquals("md:here", data.get("name"));
    assertEquals("other:there", data.get("target"));
    assertEquals(savedPool, data.get("pool"));
    assertEquals(joint, data.get("joint"));
    assertEquals("minecraft:stone", data.get("final_state"));
    assertEquals(priority, data.get("placement_priority"));
    assertEquals(priority, data.get("selection_priority"));
  }

  @ParameterizedTest(name = "anchor {0} leaves {2}")
  @CsvSource({
    "md:camp_heart, md:camp_heart, dirt_path, minecraft:dirt_path",
    "other, md:other, minecraft:stone, minecraft:stone"
  })
  void anAnchorIsAnUpwardRollableJigsawThatLeavesItsFinalState(
      final String name, final String savedName, final String below, final String savedBelow) {
    t.anchor(2, 0, 3, name, below);
    assertEquals("minecraft:jigsaw[orientation=up_north]", t.get(2, 0, 3));
    final Map<String, Object> data = t.blockData().get(new Pos(2, 0, 3));
    assertEquals(savedName, data.get("name"));
    assertEquals("minecraft:empty", data.get("target"));
    assertEquals("minecraft:empty", data.get("pool"));
    assertEquals("rollable", data.get("joint"));
    assertEquals(savedBelow, data.get("final_state"));
  }

  @ParameterizedTest(name = "an entrance facing {0} keeps the {1} floor it stands in")
  @CsvSource({"south, dirt_path, minecraft:dirt_path", "west, minecraft:stone, minecraft:stone"})
  void anEntranceFacesOutAndLeavesTheFloorItReplaced(
      final String outward, final String floor, final String savedFloor) {
    t.set(2, 0, 3, floor);
    t.entrance(2, 0, 3, "md:way_in", outward);
    assertEquals("minecraft:jigsaw[orientation=" + outward + "_up]", t.get(2, 0, 3));
    final Map<String, Object> data = t.blockData().get(new Pos(2, 0, 3));
    assertEquals("md:way_in", data.get("name"));
    assertEquals("aligned", data.get("joint"));
    assertEquals(savedFloor, data.get("final_state"));
    assertEquals("minecraft:empty", data.get("pool"));
  }

  @Test
  void anEntranceNeedsABlockToLeaveBehind() {
    assertThrows(IllegalStateException.class, () -> t.entrance(2, 0, 3, "md:way_in", "south"));
  }

  @Test
  void entitySitsInTheMiddleOfItsBlock() {
    t.entity(1, 2, 3, Nbt.compound("id", "minecraft:minecart"));
    final Map<String, Object> entity = t.entities().get(0);
    assertEquals(NbtList.doubles(1.5, 2, 3.5), entity.get("pos"));
    assertEquals(NbtList.ints(1, 2, 3), entity.get("blockPos"));
    assertEquals(Nbt.compound("id", "minecraft:minecart"), entity.get("nbt"));
  }

  @Test
  void placeAndPlaceIfEmptyWriteRawCells() {
    t.place(new Pos(0, 0, 0), "minecraft:stone");
    t.placeIfEmpty(new Pos(0, 0, 0), "minecraft:dirt");
    t.placeIfEmpty(new Pos(1, 0, 0), "minecraft:dirt");
    assertEquals("minecraft:stone", t.get(0, 0, 0));
    assertEquals("minecraft:dirt", t.get(1, 0, 0));
  }

  @Test
  void clearDataDropsOnlyTheBlockData() {
    t.set(1, 1, 1, "barrel", Nbt.compound("id", "minecraft:barrel"));
    t.clearData(new Pos(1, 1, 1));
    assertNull(t.blockData().get(new Pos(1, 1, 1)));
    assertEquals("minecraft:barrel", t.get(1, 1, 1));
  }

  @Test
  void recordsFixturesJigsawsExemptionsAndTranslationKeys() {
    t.addFixture(Fixture.at("route", new Pos(1, 1, 1), "marker"));
    t.addJigsaw(
        new Jigsaw(new Pos(0, 0, 0), "up", "north", "a", "b", "p", "minecraft:air", "aligned", 0));
    t.exempt(1, 2, 3, "ROOM", "why");
    t.addTranslationKeys(List.of("k1", "k2"));
    assertEquals(List.of(Fixture.at("route", new Pos(1, 1, 1), "marker")), t.fixtures());
    assertEquals(1, t.jigsaws().size());
    assertEquals(List.of(new Exemption(new Pos(1, 2, 3), "ROOM", "why")), t.exemptions());
    assertEquals(List.of("k1", "k2"), List.copyOf(t.translationKeys()));
  }

  @Test
  void embedCopiesCellsDataFixturesExemptionsAndKeysShifted() {
    final Template inner = new Template("md", "i", 2, 2, 2);
    inner.set(0, 0, 0, "stone", Nbt.compound("id", "x"));
    inner.set(1, 1, 1, "dirt");
    inner.addFixture(Fixture.at("route", new Pos(1, 1, 1), "marker"));
    inner.exempt(0, 1, 0, "ROOM", "why");
    inner.addTranslationKeys(List.of("k"));
    t.embed(inner, 1, 2, 3);
    assertEquals("minecraft:stone", t.get(1, 2, 3));
    assertEquals("minecraft:dirt", t.get(2, 3, 4));
    assertNull(t.get(0, 0, 0));
    assertEquals(Nbt.compound("id", "x"), t.blockData().get(new Pos(1, 2, 3)));
    assertEquals(new Pos(2, 3, 4), t.fixtures().get(0).pos());
    assertEquals(new Pos(1, 3, 3), t.exemptions().get(0).pos());
    assertTrue(t.translationKeys().contains("k"));
  }

  @Test
  void embedLeavesJigsawsAndEntitiesToTheCaller() {
    final Template inner = new Template("md", "i", 2, 2, 2);
    inner.jigsaw(0, 0, 0, "up", "a", "b");
    inner.entity(1, 1, 1, Nbt.compound());
    t.embed(inner, 1, 1, 1);
    assertEquals("minecraft:jigsaw[orientation=up_north]", t.get(1, 1, 1));
    assertTrue(t.jigsaws().isEmpty());
    assertTrue(t.entities().isEmpty());
  }

  @Test
  void embedDropsDataTheInnerCellDoesNotCarry() {
    t.set(1, 1, 1, "barrel", Nbt.compound("id", "minecraft:barrel"));
    final Template inner = new Template("md", "i", 1, 1, 1);
    inner.set(0, 0, 0, "stone");
    t.embed(inner, 1, 1, 1);
    assertEquals("minecraft:stone", t.get(1, 1, 1));
    assertNull(t.blockData().get(new Pos(1, 1, 1)));
  }

  @Test
  void embedRefusesACellOutsideTheTemplate() {
    final Template inner = new Template("md", "i", 2, 1, 1);
    inner.set(1, 0, 0, "stone");
    assertThrows(IllegalArgumentException.class, () -> t.embed(inner, t.sizeX() - 1, 0, 0));
  }

  @Test
  void itsCollectionsCannotBeChangedFromOutside() {
    assertThrows(UnsupportedOperationException.class, () -> t.cells().put(new Pos(0, 0, 0), "x"));
    assertThrows(UnsupportedOperationException.class, () -> t.blockData().clear());
    assertThrows(UnsupportedOperationException.class, () -> t.jigsaws().add(null));
    assertThrows(UnsupportedOperationException.class, () -> t.fixtures().add(null));
    assertThrows(UnsupportedOperationException.class, () -> t.exemptions().add(null));
    assertThrows(UnsupportedOperationException.class, () -> t.entities().add(null));
    assertThrows(UnsupportedOperationException.class, () -> t.translationKeys().add("k"));
  }

  @Test
  void startsWithEmptyProcessorsAndRigidProjection() {
    assertEquals("minecraft:empty", t.processors());
    assertEquals("rigid", t.projection());
    assertTrue(t.translationKeys().isEmpty());
    assertTrue(t.exemptions().isEmpty());
  }

  @Test
  void processorsAndProjectionCanBeSet() {
    t.processors("md:weathered");
    t.projection("terrain_matching");
    assertEquals("md:weathered", t.processors());
    assertEquals("terrain_matching", t.projection());
  }

  @Test
  void keepsItsOwnCopyOfBlockData() {
    final Map<String, Object> items = Nbt.compound("count", 1);
    final Map<String, Object> data =
        Nbt.compound("id", "minecraft:barrel", "items", NbtList.compounds(List.of(items)));
    t.set(1, 1, 1, "barrel", data);
    data.put("id", "changed");
    items.put("count", 2);
    assertEquals(
        Nbt.compound(
            "id",
            "minecraft:barrel",
            "items",
            NbtList.compounds(List.of(Nbt.compound("count", 1)))),
        t.blockData().get(new Pos(1, 1, 1)));
  }

  @Test
  void anEmbeddedCellDoesNotShareBlockDataWithTheInnerTemplate() {
    final Template inner = new Template("md", "i", 1, 1, 1);
    inner.set(0, 0, 0, "barrel", Nbt.compound("id", "minecraft:barrel"));
    t.embed(inner, 1, 1, 1);
    inner.blockData().get(new Pos(0, 0, 0)).put("id", "changed");
    assertEquals(Nbt.compound("id", "minecraft:barrel"), t.blockData().get(new Pos(1, 1, 1)));
  }

  @Test
  void keepsItsOwnCopyOfEntityData() {
    final Map<String, Object> data = Nbt.compound("id", "minecraft:armor_stand");
    t.entity(1, 1, 1, data);
    data.put("id", "changed");
    assertEquals(Nbt.compound("id", "minecraft:armor_stand"), t.entities().get(0).get("nbt"));
  }
}
