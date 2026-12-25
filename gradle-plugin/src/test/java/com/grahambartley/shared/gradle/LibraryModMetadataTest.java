package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LibraryModMetadataTest {

  private static final String SOURCE = "{\"id\": \"gb_guns\", \"version\": \"1\"}";
  private static final String PARENT =
      "{\"id\": \"gb_library\", \"name\": \"GB Library\", \"description\": \"Shared"
          + " code used by Graham Bartley's mods.\", \"badges\": [\"library\"]}";

  @ParameterizedTest(name = "{0} is named {1}")
  @CsvSource({"guns, GB Guns", "test-server, GB Test Server"})
  void theNameIsGbAndTheFolderInTitleCase(String folder, String name) {
    assertEquals(name, LibraryModMetadata.nameOf(folder));
  }

  @ParameterizedTest(name = "{0} has the id {1}")
  @CsvSource({"guns, gb_guns", "test-server, gb_test_server"})
  void theIdIsGbAndTheFolderWithUnderscores(String folder, String id) {
    assertEquals(id, LibraryModMetadata.idOf(folder));
  }

  @Test
  void aSourceWithoutNameOrCustomPasses() {
    assertEquals(List.of(), LibraryModMetadata.sourceProblems("guns", json(SOURCE)));
  }

  @ParameterizedTest(name = "{0} sets {1}")
  @CsvSource({"guns, name", "gore, custom"})
  void aSourceThatSetsWhatTheBuildSetsFailsNamingTheModule(String module, String key) {
    JsonObject source = json(SOURCE);
    source.add(key, new JsonObject());

    assertEquals(
        List.of(
            module
                + ": fabric.mod.json sets \""
                + key
                + "\". The build sets it for every module, so remove it."),
        LibraryModMetadata.sourceProblems(module, source));
  }

  @Test
  void writingAddsTheNameBadgeAndParent() {
    JsonObject expected =
        json(
            "{\"id\": \"gb_guns\", \"version\": \"1\", \"name\": \"GB Guns\","
                + " \"custom\": {\"modmenu\": {\"badges\": [\"library\"], \"parent\": "
                + PARENT
                + "}}}");

    assertEquals(expected, LibraryModMetadata.withLibraryMetadata("guns", json(SOURCE)));
  }

  @Test
  void writingASourceThatSetsNameFails() {
    JsonObject source = json(SOURCE);
    source.addProperty("name", "x");

    IllegalStateException thrown =
        assertThrows(
            IllegalStateException.class,
            () -> LibraryModMetadata.withLibraryMetadata("guns", source));
    assertEquals(
        "guns: fabric.mod.json sets \"name\". The build sets it for every module, so remove it.",
        thrown.getMessage());
  }

  @Test
  void aCorrectBuiltFilePasses() {
    assertEquals(List.of(), LibraryModMetadata.builtProblems("guns", built("guns")));
  }

  @Test
  void aBuiltFileOfAnotherModuleFailsOnIdAndName() {
    assertEquals(
        List.of(
            "gore: the built fabric.mod.json does not have the id \"gb_gore\"",
            "gore: the built fabric.mod.json is not named \"GB Gore\""),
        LibraryModMetadata.builtProblems("gore", built("guns")));
  }

  @Test
  void aBuiltFileWithTheOldIdFails() {
    JsonObject built = built("guns");
    built.addProperty("id", "grahambartley_guns");

    assertEquals(
        List.of("guns: the built fabric.mod.json does not have the id \"gb_guns\""),
        LibraryModMetadata.builtProblems("guns", built));
  }

  @ParameterizedTest(name = "no {0}")
  @CsvSource({"badges, library, badge", "parent, GB Library, parent"})
  void aBuiltFileMissingAModMenuEntryFails(String entry, String lacking, String kind) {
    JsonObject built = built("guns");
    modMenu(built).remove(entry);

    assertEquals(
        List.of("guns: the built fabric.mod.json lacks the Mod Menu \"" + lacking + "\" " + kind),
        LibraryModMetadata.builtProblems("guns", built));
  }

  @Test
  void aBuiltFileWithADifferentParentFails() {
    JsonObject built = built("guns");
    modMenu(built).getAsJsonObject("parent").addProperty("name", "Shared");

    assertEquals(
        List.of("guns: the built fabric.mod.json lacks the Mod Menu \"GB Library\" parent"),
        LibraryModMetadata.builtProblems("guns", built));
  }

  @Test
  void aBuiltFileWithNoModMenuSectionFailsEveryRule() {
    assertEquals(
        List.of(
            "guns: the built fabric.mod.json is not named \"GB Guns\"",
            "guns: the built fabric.mod.json lacks the Mod Menu \"library\" badge",
            "guns: the built fabric.mod.json lacks the Mod Menu \"GB Library\" parent"),
        LibraryModMetadata.builtProblems("guns", json(SOURCE)));
  }

  @Test
  void theModJsonIsReadFromTheRootOfAJar() throws IOException {
    JsonObject built = built("guns");
    byte[] jar = jar("fabric.mod.json", built.toString());

    assertEquals(built, LibraryModMetadata.readFromJar(new ByteArrayInputStream(jar)));
  }

  @Test
  void aJarWithoutAModJsonFails() throws IOException {
    byte[] jar = jar("META-INF/jars/fabric.mod.json", SOURCE);

    assertThrows(
        IllegalStateException.class,
        () -> LibraryModMetadata.readFromJar(new ByteArrayInputStream(jar)));
  }

  @Test
  void mainWritesTheSourceWithLibraryMetadata(@TempDir Path dir) throws IOException {
    Path source = dir.resolve("source.json");
    Path target = dir.resolve("out/fabric.mod.json");
    Files.writeString(source, SOURCE);

    LibraryModMetadata.main(new String[] {"write", "guns", source.toString(), target.toString()});

    assertEquals(built("guns"), json(Files.readString(target)));
  }

  @Test
  void mainVerifyFailsOnAJarMissingTheMetadataNamingTheModule(@TempDir Path dir)
      throws IOException {
    Path jar = dir.resolve("guns.jar");
    Files.write(jar, jar("fabric.mod.json", SOURCE));

    IllegalStateException thrown =
        assertThrows(
            IllegalStateException.class,
            () -> LibraryModMetadata.main(new String[] {"verify", "guns", jar.toString()}));
    assertTrue(thrown.getMessage().contains("guns: the built fabric.mod.json is not named"));
  }

  @Test
  void mainVerifyPassesOnACorrectJar(@TempDir Path dir) throws IOException {
    Path jar = dir.resolve("guns.jar");
    Files.write(jar, jar("fabric.mod.json", built("guns").toString()));

    LibraryModMetadata.main(new String[] {"verify", "guns", jar.toString()});
  }

  @Test
  void mainRefusesTheWrongArguments() {
    assertThrows(
        IllegalArgumentException.class,
        () -> LibraryModMetadata.main(new String[] {"verify", "guns"}));
  }

  private static JsonObject built(String module) {
    return LibraryModMetadata.withLibraryMetadata(module, json(SOURCE));
  }

  private static JsonObject modMenu(JsonObject built) {
    return built.getAsJsonObject("custom").getAsJsonObject("modmenu");
  }

  private static JsonObject json(String text) {
    return JsonParser.parseString(text).getAsJsonObject();
  }

  private static byte[] jar(String entry, String content) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry(entry));
      zip.write(content.getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();
    }
    return bytes.toByteArray();
  }
}
