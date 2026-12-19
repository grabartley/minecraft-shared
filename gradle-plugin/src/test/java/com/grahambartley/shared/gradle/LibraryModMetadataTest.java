package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class LibraryModMetadataTest {

  private static final String SOURCE = "{\"id\": \"grahambartley_guns\", \"version\": \"1\"}";
  private static final String PARENT =
      "{\"id\": \"grahambartley_shared\", \"name\": \"GB Library\", \"description\": \"Shared"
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
            "{\"id\": \"grahambartley_guns\", \"version\": \"1\", \"name\": \"GB Guns\","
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
  void aBuiltFileWithTheWrongNameFails() {
    assertEquals(
        List.of("gore: the built fabric.mod.json is not named \"GB Gore\""),
        LibraryModMetadata.builtProblems("gore", built("guns")));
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
