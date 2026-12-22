package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FabricModJsonTest {

  @TempDir private Path folder;

  @Test
  void readsTheIdAndName() throws IOException {
    assertEquals(
        new FabricModJson("heistcraft", "HeistCraft", false, false),
        FabricModJson.read(write("{\"id\": \"heistcraft\", \"name\": \"HeistCraft\"}")));
  }

  @Test
  void aModWithNoNameIsNamedAfterItsId() throws IOException {
    assertEquals(
        new FabricModJson("volley", "volley", false, false),
        FabricModJson.read(write("{\"id\": \"volley\"}")));
  }

  @Test
  void aTemplatedVersionDoesNotStopTheRead() throws IOException {
    assertEquals(
        "loot_lock",
        FabricModJson.read(write("{\"id\": \"loot_lock\", \"version\": \"${version}\"}")).id());
  }

  @Test
  void aModWithADataGeneratorSaysSo() throws IOException {
    assertTrue(
        FabricModJson.read(
                write(
                    "{\"id\": \"dogs-unleashed\", \"entrypoints\": {\"fabric-datagen\": [\"a.B\"]}}"))
            .generatesData());
  }

  @Test
  void aModWithOtherEntrypointsDoesNotGenerateData() throws IOException {
    assertFalse(
        FabricModJson.read(write("{\"id\": \"volley\", \"entrypoints\": {\"main\": [\"a.B\"]}}"))
            .generatesData());
  }

  @Test
  void aModThatListsGametestsSaysSo() throws IOException {
    FabricModJson mod =
        FabricModJson.read(
            write("{\"id\": \"volley\", \"entrypoints\": {\"fabric-gametest\": [\"a.B\"]}}"));

    assertTrue(mod.listsGametests());
    assertFalse(mod.generatesData());
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"id\": \"  \"}", "{\"id\": {}}", "{\"name\": \"Volley\"}"})
  void aModWithNoIdIsRefused(String json) throws IOException {
    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> FabricModJson.read(write(json)));
    assertTrue(error.getMessage().contains("has no id"), error.getMessage());
  }

  @Test
  void aFileThatIsNotAnObjectIsRefused() throws IOException {
    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> FabricModJson.read(write("[1, 2]")));
    assertTrue(error.getMessage().contains("JSON object"), error.getMessage());
  }

  @Test
  void brokenJsonIsRefused() throws IOException {
    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> FabricModJson.read(write("{\"id\": ")));
    assertTrue(error.getMessage().contains("not valid JSON"), error.getMessage());
  }

  @Test
  void aMissingFileIsRefused() {
    Path missing = folder.resolve("fabric.mod.json");

    IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> FabricModJson.read(missing));
    assertTrue(error.getMessage().contains("is missing"), error.getMessage());
  }

  private Path write(String json) throws IOException {
    return Files.writeString(folder.resolve("fabric.mod.json"), json);
  }
}
