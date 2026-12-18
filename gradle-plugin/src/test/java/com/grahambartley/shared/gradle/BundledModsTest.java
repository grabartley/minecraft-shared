package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class BundledModsTest {

  private static final List<String> PACKAGES = List.of("com/terraformersmc/modmenu/");
  private static final List<String> MOD_IDS = List.of("modmenu", "geckolib");

  @Test
  void aJarWithOnlyItsOwnCodePasses() throws IOException {
    byte[] jar =
        jar(
            Map.of(
                "fabric.mod.json",
                text("{\"id\": \"modmenu\"}"),
                "com/grahambartley/heistcraft/HeistCraft.class",
                new byte[] {1}));

    assertEquals(List.of(), find(jar));
  }

  @Test
  void aShadedPackageIsFound() throws IOException {
    byte[] jar = jar(Map.of("com/terraformersmc/modmenu/api/ModMenuApi.class", new byte[] {1}));

    assertEquals(List.of("com/terraformersmc/modmenu/api/ModMenuApi.class"), find(jar));
  }

  @Test
  void aNestedJarOfAForbiddenModIsFound() throws IOException {
    byte[] nested = jar(Map.of("fabric.mod.json", text("{\"id\": \"geckolib\"}")));
    byte[] jar = jar(Map.of("META-INF/jars/geckolib.jar", nested));

    assertEquals(
        List.of("META-INF/jars/geckolib.jar!/fabric.mod.json (mod id geckolib)"), find(jar));
  }

  @Test
  void aNestedJarOfAnAllowedModPasses() throws IOException {
    byte[] nested = jar(Map.of("fabric.mod.json", text("{\"id\": \"minecraft_shared_common\"}")));
    byte[] jar = jar(Map.of("META-INF/jars/common.jar", nested));

    assertEquals(List.of(), find(jar));
  }

  @Test
  void jarsNestedInsideNestedJarsAreSearched() throws IOException {
    byte[] inner = jar(Map.of("com/terraformersmc/modmenu/ModMenu.class", new byte[] {1}));
    byte[] middle = jar(Map.of("META-INF/jars/inner.jar", inner));
    byte[] jar = jar(Map.of("META-INF/jars/middle.jar", middle));

    assertEquals(
        List.of(
            "META-INF/jars/middle.jar!/META-INF/jars/inner.jar!/com/terraformersmc/modmenu/ModMenu.class"),
        find(jar));
  }

  @Test
  void aNestedModJsonThatCannotBeReadFailsTheCheck() throws IOException {
    byte[] nested = jar(Map.of("fabric.mod.json", text("{\"id\": ")));
    byte[] jar = jar(Map.of("META-INF/jars/broken.jar", nested));

    IllegalStateException error = assertThrows(IllegalStateException.class, () -> find(jar));
    assertTrue(
        error.getMessage().contains("META-INF/jars/broken.jar!/fabric.mod.json"),
        error.getMessage());
  }

  @Test
  void aNestedModJsonWithNoIdFailsTheCheck() throws IOException {
    byte[] nested = jar(Map.of("fabric.mod.json", text("{}")));
    byte[] jar = jar(Map.of("META-INF/jars/no-id.jar", nested));

    IllegalStateException error = assertThrows(IllegalStateException.class, () -> find(jar));
    assertTrue(error.getMessage().contains("has no mod id"), error.getMessage());
  }

  private static List<String> find(byte[] jar) throws IOException {
    return BundledMods.find(new ByteArrayInputStream(jar), PACKAGES, MOD_IDS);
  }

  private static byte[] text(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] jar(Map<String, byte[]> entries) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      for (Map.Entry<String, byte[]> entry : new LinkedHashMap<>(entries).entrySet()) {
        zip.putNextEntry(new ZipEntry(entry.getKey()));
        zip.write(entry.getValue());
        zip.closeEntry();
      }
    }
    return bytes.toByteArray();
  }
}
