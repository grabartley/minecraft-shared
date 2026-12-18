package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class UnmappedNamesTest {

  private static final String MIXIN = "com/example/mixin/WitherEntityMixin.class";

  @Test
  void remappedNamesPass() throws IOException {
    byte[] jar = jar(Map.of(MIXIN, text("Lnet/minecraft/class_1528; method_5643 field_1234")));

    assertEquals(List.of(), UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void aNamedClassInAMixinStringIsFound() throws IOException {
    byte[] jar =
        jar(
            Map.of(
                MIXIN,
                text("classValue=net/minecraft/entity/projectile/PersistentProjectileEntity")));

    assertEquals(
        List.of(MIXIN + " -> net/minecraft/entity/projectile/PersistentProjectileEntity"),
        UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void aDottedNamedClassIsFound() throws IOException {
    byte[] jar = jar(Map.of(MIXIN, text("net.minecraft.entity.boss.WitherEntity")));

    assertEquals(
        List.of(MIXIN + " -> net.minecraft.entity.boss.WitherEntity"),
        UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void entryPointsIntermediaryKeepsArePassed() throws IOException {
    byte[] jar =
        jar(
            Map.of(
                MIXIN,
                text(
                    "net/minecraft/client/main/Main net/minecraft/server/MinecraftServer"
                        + " Lnet/minecraft/server/MinecraftServer$class_6414;")));

    assertEquals(List.of(), UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void anInnerClassOfANamedClassIsFound() throws IOException {
    byte[] jar = jar(Map.of(MIXIN, text("Lnet/minecraft/entity/Entity$RemovalReason;")));

    assertEquals(
        List.of(MIXIN + " -> net/minecraft/entity/Entity$RemovalReason"),
        UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void aNamedClassInANestedJarIsFound() throws IOException {
    byte[] nested = jar(Map.of(MIXIN, text("Lnet/minecraft/entity/boss/WitherEntity;")));
    byte[] jar = jar(Map.of("META-INF/jars/guns.jar", nested));

    assertEquals(
        List.of("META-INF/jars/guns.jar!/" + MIXIN + " -> net/minecraft/entity/boss/WitherEntity"),
        UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void aJarBuiltWithRefmapRemappingIsFound() throws IOException {
    byte[] nested =
        jar(Map.of("META-INF/MANIFEST.MF", text("Fabric-Loom-Mixin-Remap-Type: mixin\r\n")));
    byte[] jar = jar(Map.of("META-INF/jars/old.jar", nested));

    List<String> found = UnmappedNames.find(new ByteArrayInputStream(jar));

    assertEquals(1, found.size());
    assertTrue(found.get(0).startsWith("META-INF/jars/old.jar!/META-INF/MANIFEST.MF -> "));
  }

  @Test
  void aJarBuiltWithStaticRemappingPasses() throws IOException {
    byte[] jar =
        jar(Map.of("META-INF/MANIFEST.MF", text("Fabric-Loom-Mixin-Remap-Type: static\r\n")));

    assertEquals(List.of(), UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void namesOutsideClassFilesAreIgnored() throws IOException {
    byte[] jar = jar(Map.of("assets/example/notes.txt", text("net/minecraft/entity/Entity")));

    assertEquals(List.of(), UnmappedNames.find(new ByteArrayInputStream(jar)));
  }

  @Test
  void theMessageNamesEachFindingAndTheFix() {
    String message = UnmappedNames.message(List.of("a.jar: X.class -> net/minecraft/Foo"));

    assertTrue(message.contains("a.jar: X.class -> net/minecraft/Foo"));
    assertTrue(message.contains("class literal"));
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
