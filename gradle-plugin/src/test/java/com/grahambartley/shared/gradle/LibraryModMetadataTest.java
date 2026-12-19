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

class LibraryModMetadataTest {

  private static final String SOURCE = "{\"id\": \"gb_guns\", \"version\": \"1\"}";
  private static final String PARENT =
      "{\"id\": \"gb_library\", \"name\": \"GB Library\", \"description\": \"Shared"
          + " code used by Graham Bartley's mods.\", \"badges\": [\"library\"]}";

  @Test
  void aOneWordFolderIsNamedInTitleCase() {
    assertEquals("GB Guns", LibraryModMetadata.nameOf("guns"));
  }

  @Test
  void dashesInAFolderBecomeSpaces() {
    assertEquals("GB Test Server", LibraryModMetadata.nameOf("test-server"));
  }

  @Test
  void theIdIsGbAndTheFolderName() {
    assertEquals("gb_guns", LibraryModMetadata.idOf("guns"));
  }

  @Test
  void dashesInAFolderBecomeUnderscoresInTheId() {
    assertEquals("gb_test_server", LibraryModMetadata.idOf("test-server"));
  }

  @Test
  void theParentIsTheGbLibraryGroup() {
    assertEquals(json(PARENT), LibraryModMetadata.parent());
  }

  @Test
  void aSourceWithoutNameOrCustomPasses() {
    assertEquals(List.of(), LibraryModMetadata.sourceProblems("guns", json(SOURCE)));
  }

  @Test
  void aSourceThatSetsNameFailsNamingTheModule() {
    JsonObject source = json(SOURCE);
    source.addProperty("name", "x");

    assertEquals(
        List.of(
            "guns: fabric.mod.json sets \"name\". The build sets it for every module, so"
                + " remove it."),
        LibraryModMetadata.sourceProblems("guns", source));
  }

  @Test
  void aSourceThatSetsCustomFailsNamingTheModule() {
    JsonObject source = json(SOURCE);
    source.add("custom", new JsonObject());

    assertEquals(
        List.of(
            "gore: fabric.mod.json sets \"custom\". The build sets it for every module, so"
                + " remove it."),
        LibraryModMetadata.sourceProblems("gore", source));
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

  @Test
  void aBuiltFileMissingTheBadgeFails() {
    JsonObject built = built("guns");
    modMenu(built).remove("badges");

    assertEquals(
        List.of("guns: the built fabric.mod.json lacks the Mod Menu \"library\" badge"),
        LibraryModMetadata.builtProblems("guns", built));
  }

  @Test
  void aBuiltFileMissingTheParentFails() {
    JsonObject built = built("guns");
    modMenu(built).remove("parent");

    assertEquals(
        List.of("guns: the built fabric.mod.json lacks the Mod Menu \"GB Library\" parent"),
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
