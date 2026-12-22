package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class ApiSignaturesTest {

  private static final Set<String> API =
      Set.of("com.grahambartley.shared.demo.api", "com.grahambartley.shared.other.api");
  private static final String OWNER = "com/grahambartley/shared/demo/api/Door";
  private static final String INTERNAL = "com/grahambartley/shared/demo/rule/Lock";
  private static final String LEAK = " exposes com.grahambartley.shared.demo.rule.Lock";
  private static final String DOOR = "com.grahambartley.shared.demo.api.Door";

  @ParameterizedTest
  @ValueSource(
      strings = {
        "()Lcom/grahambartley/shared/demo/api/Door$Side;",
        "(Lcom/grahambartley/shared/other/api/Key;)V",
        "(Lcom/grahambartley/heistcraft/Vault;Ljava/lang/String;)V"
      })
  void apiTypesAndTypesOutsideTheLibraryPass(String descriptor) throws IOException {
    ClassWriter door = type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object");
    door.visitMethod(Opcodes.ACC_PUBLIC, "open", descriptor, null, null);

    assertEquals(Set.of(), leaks(door, OWNER));
  }

  @ParameterizedTest
  @CsvSource({
    "1, (Lcom/grahambartley/shared/demo/rule/Lock;)V,",
    "4, ()Lcom/grahambartley/shared/demo/rule/Lock;,",
    "1, ()Ljava/util/List;, ()Ljava/util/List<Lcom/grahambartley/shared/demo/rule/Lock;>;"
  })
  void aPublicOrProtectedMethodThatNamesAnInternalTypeIsFound(
      int access, String descriptor, String signature) throws IOException {
    ClassWriter door = type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object");
    door.visitMethod(access, "open", descriptor, signature, null);

    assertEquals(Set.of(DOOR + ".open()" + LEAK), leaks(door, OWNER));
  }

  @Test
  void anInternalFieldTypeIsFound() throws IOException {
    ClassWriter door = type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object");
    door.visitField(Opcodes.ACC_PUBLIC, "lock", "L" + INTERNAL + ";", null, null);

    assertEquals(Set.of(DOOR + ".lock" + LEAK), leaks(door, OWNER));
  }

  @Test
  void anInternalThrownTypeIsFound() throws IOException {
    ClassWriter door = type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object");
    door.visitMethod(Opcodes.ACC_PUBLIC, "open", "()V", null, new String[] {INTERNAL});

    assertEquals(Set.of(DOOR + ".open()" + LEAK), leaks(door, OWNER));
  }

  @Test
  void anInternalSupertypeIsFound() throws IOException {
    assertEquals(
        Set.of(DOOR + LEAK), leaks(type(Opcodes.ACC_PUBLIC, OWNER, null, INTERNAL), OWNER));
    assertEquals(
        Set.of(DOOR + LEAK),
        leaks(type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", INTERNAL), OWNER));
  }

  @Test
  void privateMembersAndClassesModsCannotReachPass() throws IOException {
    ClassWriter door = type(Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object");
    door.visitField(Opcodes.ACC_PRIVATE, "lock", "L" + INTERNAL + ";", null, null);
    door.visitMethod(0, "lock", "()L" + INTERNAL + ";", null, null);
    ClassWriter hidden = type(0, OWNER, null, INTERNAL);
    hidden.visitMethod(Opcodes.ACC_PUBLIC, "lock", "()L" + INTERNAL + ";", null, null);

    assertEquals(Set.of(), leaks(door, OWNER));
    assertEquals(Set.of(), leaks(hidden, OWNER));
  }

  @Test
  void aJarWithNoApiClassIsRefused() {
    ClassWriter lock = type(Opcodes.ACC_PUBLIC, INTERNAL, null, "java/lang/Object");

    assertThrows(IllegalStateException.class, () -> leaks(lock, INTERNAL));
  }

  private static ClassWriter type(
      int access, String name, String signature, String superName, String... interfaces) {
    ClassWriter writer = new ClassWriter(0);
    writer.visit(Opcodes.V21, access, name, signature, superName, interfaces);
    return writer;
  }

  private static Set<String> leaks(ClassWriter writer, String name) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry(name + ".class"));
      zip.write(writer.toByteArray());
      zip.closeEntry();
    }
    return ApiSignatures.leaks(new ByteArrayInputStream(bytes.toByteArray()), API);
  }
}
