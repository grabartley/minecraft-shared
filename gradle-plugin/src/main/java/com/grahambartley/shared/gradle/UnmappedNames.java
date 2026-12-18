package com.grahambartley.shared.gradle;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class UnmappedNames {

  private static final Pattern NAMED_REFERENCE =
      Pattern.compile("net[/.]minecraft[/.](?!class_\\d)[A-Za-z_$][A-Za-z0-9_$/.]*");
  private static final Set<String> KEPT_BY_INTERMEDIARY =
      Set.of(
          "net/minecraft/client/ClientBrandRetriever",
          "net/minecraft/client/main/Main",
          "net/minecraft/data/Main",
          "net/minecraft/obfuscate/DontObfuscate",
          "net/minecraft/server/Main",
          "net/minecraft/server/MinecraftServer",
          "net/minecraft/util/profiling/jfr/event/ChunkGenerationEvent",
          "net/minecraft/util/profiling/jfr/event/ChunkRegionReadEvent",
          "net/minecraft/util/profiling/jfr/event/ChunkRegionWriteEvent",
          "net/minecraft/util/profiling/jfr/event/NetworkSummaryEvent",
          "net/minecraft/util/profiling/jfr/event/PacketReceivedEvent",
          "net/minecraft/util/profiling/jfr/event/PacketSentEvent",
          "net/minecraft/util/profiling/jfr/event/ServerTickTimeEvent",
          "net/minecraft/util/profiling/jfr/event/WorldLoadFinishedEvent");
  private static final String NESTED_JARS = "META-INF/jars/";
  private static final String MANIFEST = "META-INF/MANIFEST.MF";
  private static final String REFMAP_REMAPPING = "Fabric-Loom-Mixin-Remap-Type: mixin";

  private UnmappedNames() {}

  public static List<String> find(InputStream jar) throws IOException {
    List<String> found = new ArrayList<>();
    scan(new ZipInputStream(jar), "", found);
    return found;
  }

  public static void main(String[] args) throws IOException {
    List<String> found = new ArrayList<>();
    for (String jar : args) {
      try (InputStream in = Files.newInputStream(Path.of(jar))) {
        find(in).forEach(name -> found.add(jar + ": " + name));
      }
    }
    if (!found.isEmpty()) {
      throw new IllegalStateException(message(found));
    }
  }

  static String message(List<String> found) {
    return "Minecraft names that were not remapped, so they fail in a normal install:\n"
        + String.join("\n", found)
        + "\nUse a class literal or a MixinExtras expression instead of a name in a string.";
  }

  private static void scan(ZipInputStream zip, String location, List<String> found)
      throws IOException {
    ZipEntry entry;
    while ((entry = zip.getNextEntry()) != null) {
      String name = entry.getName();
      if (name.equals(MANIFEST)
          && new String(zip.readAllBytes(), StandardCharsets.UTF_8).contains(REFMAP_REMAPPING)) {
        found.add(
            location
                + MANIFEST
                + " -> built with refmap mixin remapping, which cannot be checked; build with"
                + " Loom's static mixin remapping");
      } else if (name.endsWith(".class")) {
        for (String reference : references(zip.readAllBytes())) {
          found.add(location + name + " -> " + reference);
        }
      } else if (name.startsWith(NESTED_JARS) && name.endsWith(".jar")) {
        scan(
            new ZipInputStream(new ByteArrayInputStream(zip.readAllBytes())),
            location + name + "!/",
            found);
      }
    }
  }

  private static Set<String> references(byte[] classFile) {
    Set<String> references = new TreeSet<>();
    Matcher matcher = NAMED_REFERENCE.matcher(new String(classFile, StandardCharsets.ISO_8859_1));
    while (matcher.find()) {
      String reference = matcher.group();
      String outer = reference.replace('.', '/').split("\\$", 2)[0];
      if (!KEPT_BY_INTERMEDIARY.contains(outer)) {
        references.add(reference);
      }
    }
    return references;
  }
}
