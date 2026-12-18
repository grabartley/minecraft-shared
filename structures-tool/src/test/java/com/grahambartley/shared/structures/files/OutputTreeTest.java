package com.grahambartley.shared.structures.files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtFiles;
import com.grahambartley.shared.structures.nbt.NbtWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OutputTreeTest {

  @TempDir Path root;

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"t.nbt", "a/b/c.nbt", "structure/hunter_camp/camp.nbt"})
  void writesGzippedNbtThatReadsBackAsTheSamePayload(final String path) {
    new OutputTree(root).nbt(path, Nbt.compound("x", 1));
    assertArrayEquals(NbtWriter.bytes(Nbt.compound("x", 1)), NbtFiles.payload(root.resolve(path)));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"a.nbt", "a/b.nbt"})
  void refusesASecondWriteToTheSamePath(final String path) {
    final OutputTree tree = new OutputTree(root);
    tree.nbt(path, Nbt.compound());
    assertThrows(IllegalStateException.class, () -> tree.nbt(path, Nbt.compound("x", 1)));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"a.nbt", "a.nbt b/c.nbt", "x/y.nbt x/z.nbt w.nbt"})
  void remembersEveryFileItWasAskedToWrite(final String paths) {
    final OutputTree tree = new OutputTree(root);
    Arrays.stream(paths.split(" ")).forEach(path -> tree.nbt(path, Nbt.compound()));
    assertEquals(Set.of(paths.split(" ")), tree.written());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"a.json", "a/b/c.json", "worldgen/template_pool/x.json"})
  void writesJsonAsUtf8IntoNestedFolders(final String path) throws IOException {
    new OutputTree(root).json(path, "{\"name\": \"caf\u00e9\"}\n");
    assertEquals("{\"name\": \"caf\u00e9\"}\n", Files.readString(root.resolve(path)));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"a.json", "a/b.json"})
  void refusesASecondJsonWriteToTheSamePath(final String path) {
    final OutputTree tree = new OutputTree(root);
    tree.json(path, "{}");
    assertThrows(IllegalStateException.class, () -> tree.json(path, "[]"));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"a.json", "a.nbt"})
  void refusesJsonAndNbtWritesToTheSamePath(final String path) {
    final OutputTree tree = new OutputTree(root);
    tree.json(path, "{}");
    assertThrows(IllegalStateException.class, () -> tree.nbt(path, Nbt.compound()));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"b.json a.nbt", "worldgen/a.json structure/b.nbt"})
  void remembersJsonAndNbtFilesAlike(final String paths) {
    final String[] files = paths.split(" ");
    final OutputTree tree = new OutputTree(root);
    tree.json(files[0], "{}");
    tree.nbt(files[1], Nbt.compound());
    assertEquals(Set.of(files), tree.written());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"b.nbt a.nbt", "z/y.json a/b.nbt m.json"})
  void listsWhatItWroteInPathOrder(final String paths) {
    final OutputTree tree = new OutputTree(root);
    Arrays.stream(paths.split(" ")).forEach(path -> tree.json(path, "{}"));
    assertEquals(Arrays.stream(paths.split(" ")).sorted().toList(), List.copyOf(tree.written()));
  }
}
