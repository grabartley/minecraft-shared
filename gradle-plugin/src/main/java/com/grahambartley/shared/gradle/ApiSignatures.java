package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class ApiSignatures {

  private static final Pattern LIBRARY_TYPE =
      Pattern.compile("com/grahambartley/shared/[A-Za-z0-9_$/]+");

  private ApiSignatures() {}

  public static Set<String> leaks(InputStream jar, Set<String> apiPackages) throws IOException {
    Set<String> leaks = new TreeSet<>();
    boolean found = false;
    ZipInputStream zip = new ZipInputStream(jar);
    ZipEntry entry;
    while ((entry = zip.getNextEntry()) != null) {
      if (entry.getName().endsWith(".class") && isApi(entry.getName(), apiPackages)) {
        found = true;
        new ClassReader(zip.readAllBytes())
            .accept(
                new Signatures(apiPackages, leaks),
                ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
      }
    }
    if (!found) {
      throw new IllegalStateException("The jar has no class in an API package: " + apiPackages);
    }
    return leaks;
  }

  public static void main(String[] args) throws IOException {
    Set<String> apiPackages = Set.of(args[0].split(","));
    try (InputStream jar = Files.newInputStream(Path.of(args[1]))) {
      Set<String> leaks = leaks(jar, apiPackages);
      if (!leaks.isEmpty()) {
        throw new IllegalStateException(
            "Public API that exposes a type outside the API packages:\n"
                + String.join("\n", leaks)
                + "\nMove the type into an API package, or keep it out of the signature.");
      }
    }
  }

  private static boolean isApi(String path, Set<String> apiPackages) {
    int end = path.lastIndexOf('/');
    return end > 0 && apiPackages.contains(path.substring(0, end).replace('/', '.'));
  }

  private static final class Signatures extends ClassVisitor {

    private final Set<String> apiPackages;
    private final Set<String> leaks;
    private String owner;
    private boolean visible;

    private Signatures(Set<String> apiPackages, Set<String> leaks) {
      super(Opcodes.ASM9);
      this.apiPackages = apiPackages;
      this.leaks = leaks;
    }

    @Override
    public void visit(
        int version,
        int access,
        String name,
        String signature,
        String superName,
        String[] interfaces) {
      owner = name.replace('/', '.');
      visible = isVisible(access);
      check(owner, access, superName, signature, List.of(interfaces));
    }

    @Override
    public FieldVisitor visitField(
        int access, String name, String descriptor, String signature, Object value) {
      check(owner + "." + name, access, descriptor, signature, List.of());
      return null;
    }

    @Override
    public MethodVisitor visitMethod(
        int access, String name, String descriptor, String signature, String[] exceptions) {
      check(
          owner + "." + name + "()",
          access,
          descriptor,
          signature,
          exceptions == null ? List.of() : List.of(exceptions));
      return null;
    }

    private void check(
        String member, int access, String descriptor, String signature, List<String> others) {
      if (!visible || !isVisible(access)) {
        return;
      }
      Matcher types =
          LIBRARY_TYPE.matcher(descriptor + " " + signature + " " + String.join(" ", others));
      while (types.find()) {
        if (!isApi(types.group(), apiPackages)) {
          leaks.add(member + " exposes " + types.group().replace('/', '.'));
        }
      }
    }

    private static boolean isVisible(int access) {
      return (access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0
          && (access & Opcodes.ACC_SYNTHETIC) == 0;
    }
  }
}
