package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.structures.files.OutputTree;
import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtFiles;
import com.grahambartley.shared.structures.nbt.NbtList;
import com.grahambartley.shared.structures.nbt.NbtReader;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TemplateSaverTest {

  @TempDir Path root;

  @ParameterizedTest(name = "{0} cells of {1} states")
  @CsvSource({"stone stone stone, 1", "stone dirt stone, 2", "stone dirt grass_block, 3"})
  void sharesOnePaletteEntryPerState(final String states, final int palette) {
    final String[] cells = states.split(" ");
    final Template t = new Template("md", "p", 1, cells.length, 1);
    for (int y = 0; y < cells.length; y++) {
      t.set(0, y, 0, cells[y]);
    }
    final Map<String, Object> tag = TemplateSaver.rootTag(t);
    assertEquals(palette, ((NbtList) tag.get("palette")).items().size());
    assertEquals(Map.of("Name", "minecraft:stone"), ((NbtList) tag.get("palette")).items().get(0));
  }

  @Test
  void writesBlocksInYThenXThenZOrderWhateverOrderTheyWereSet() {
    final Template t = new Template("md", "p", 2, 2, 1);
    t.set(0, 1, 0, "stone");
    t.set(1, 0, 0, "dirt");
    t.set(0, 0, 0, "stone");
    final NbtList blocks = (NbtList) TemplateSaver.rootTag(t).get("blocks");
    assertEquals(NbtList.ints(0, 0, 0), ((Map<?, ?>) blocks.items().get(0)).get("pos"));
    assertEquals(NbtList.ints(1, 0, 0), ((Map<?, ?>) blocks.items().get(1)).get("pos"));
    assertEquals(NbtList.ints(0, 1, 0), ((Map<?, ?>) blocks.items().get(2)).get("pos"));
  }

  @Test
  void writesTheSizeAndKeysInTheOrderTheGameWrites() {
    final Template t = new Template("md", "p", 3, 4, 5);
    final Map<String, Object> tag = TemplateSaver.rootTag(t);
    assertEquals(
        List.of("DataVersion", "size", "palette", "blocks", "entities"), List.copyOf(tag.keySet()));
    assertEquals(NbtList.ints(3, 4, 5), tag.get("size"));
  }

  @ParameterizedTest(name = "{0}[{1}={2}]")
  @CsvSource({"chain, axis, y", "lantern, hanging, true", "campfire, lit, false"})
  void writesPropertiesAndTheDataVersion(
      final String block, final String property, final String value) {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.set(0, 0, 0, BlockState.of(block, property, value));
    final Map<String, Object> tag = TemplateSaver.rootTag(t);
    assertEquals(TemplateSaver.DATA_VERSION, tag.get("DataVersion"));
    assertEquals(
        Map.of("Name", "minecraft:" + block, "Properties", Map.of(property, value)),
        ((NbtList) tag.get("palette")).items().get(0));
  }

  @Test
  void keepsBlockDataAndEntities() {
    final Template t = new Template("md", "p", 1, 2, 1);
    t.set(0, 0, 0, "chest", Nbt.compound("id", "minecraft:chest"));
    t.set(0, 1, 0, "air");
    t.entity(0, 1, 0, Nbt.compound("id", "minecraft:pig"));
    final Map<String, Object> tag = TemplateSaver.rootTag(t);
    final NbtList blocks = (NbtList) tag.get("blocks");
    assertEquals(
        Nbt.compound("id", "minecraft:chest"), ((Map<?, ?>) blocks.items().get(0)).get("nbt"));
    assertFalse(((Map<?, ?>) blocks.items().get(1)).containsKey("nbt"));
    assertEquals(1, ((NbtList) tag.get("entities")).items().size());
  }

  @Test
  void writesExemptionsOnlyWhenThereAreAny() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.set(0, 0, 0, "stone");
    assertFalse(TemplateSaver.rootTag(t).containsKey(TemplateSaver.EXEMPTIONS));
    t.exempt(0, 0, 0, "ROOM", "why");
    final NbtList exemptions = (NbtList) TemplateSaver.rootTag(t).get(TemplateSaver.EXEMPTIONS);
    assertEquals(
        List.of(Map.of("pos", NbtList.ints(0, 0, 0), "rule", "ROOM", "reason", "why")),
        exemptions.items());
  }

  @Test
  void acceptsFixturesAndJigsawsThatAreStillInPlace() {
    final Template t = new Template("md", "p", 2, 1, 1);
    t.set(0, 0, 0, "md:vault_marker[kind=entrance]");
    t.addFixture(Fixture.at("entrance", new Pos(0, 0, 0), "vault_marker"));
    t.jigsaw(1, 0, 0, "up", "a", "b");
    assertDoesNotThrow(() -> TemplateSaver.checkKept(t));
  }

  @Test
  void refusesAFixtureThatWasBuiltOver() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.set(0, 0, 0, "md:vault_marker[kind=entrance]");
    t.addFixture(Fixture.at("entrance", new Pos(0, 0, 0), "vault_marker"));
    t.set(0, 0, 0, "stone");
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }

  @Test
  void refusesAFixtureWhoseCellWasNeverSet() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.addFixture(Fixture.at("lamp", new Pos(0, 0, 0), "vault_lamp"));
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }

  @Test
  void refusesAJigsawThatWasBuiltOver() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.jigsaw(0, 0, 0, "up", "a", "b");
    t.set(0, 0, 0, "stone");
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }

  @Test
  void saveRefusesATemplateWithABuiltOverJigsaw() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.jigsaw(0, 0, 0, "up", "a", "b");
    t.set(0, 0, 0, "stone");
    final TemplateSaver saver = new TemplateSaver(Connections.vanilla());
    final OutputTree out = new OutputTree(root);
    assertThrows(IllegalStateException.class, () -> saver.save(t, out));
  }

  @ParameterizedTest(name = "a fence beside {0} connects east: {1}")
  @CsvSource({"stone, true", "air, false", "oak_fence, true", "md:coffin, false"})
  void savesConnectedStatesUnderTheStructureFolder(final String neighbour, final String east) {
    final Template t = new Template("md", "vault/x/piece", 2, 1, 1);
    t.set(0, 0, 0, "oak_fence");
    t.set(1, 0, 0, neighbour);
    new TemplateSaver(Connections.withPartialBlocks("coffin")).save(t, new OutputTree(root));
    final Map<String, Object> read =
        NbtReader.read(NbtFiles.payload(root.resolve("structure/vault/x/piece.nbt")));
    final Map<?, ?> fence = (Map<?, ?>) ((NbtList) read.get("palette")).items().get(0);
    assertEquals(east, ((Map<?, ?>) fence.get("Properties")).get("east"));
  }

  @Test
  void refusesAJigsawReplacedByOneFacingAnotherWay() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.jigsaw(0, 0, 0, "up", "a", "b");
    t.set(0, 0, 0, "jigsaw[orientation=east_up]", Nbt.compound("id", "minecraft:jigsaw"));
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }

  @Test
  void refusesAJigsawThatLostItsBlockData() {
    final Template t = new Template("md", "p", 1, 1, 1);
    t.jigsaw(0, 0, 0, "up", "a", "b");
    t.set(0, 0, 0, "jigsaw[orientation=up_north]");
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }

  @Test
  void refusesABlockOutsideTheTemplate() {
    final Template t = new Template("md", "p", 2, 1, 1);
    t.set(1, 0, 0, "stone");
    t.resize(1, 1, 1);
    assertThrows(IllegalStateException.class, () -> TemplateSaver.checkKept(t));
  }
}
