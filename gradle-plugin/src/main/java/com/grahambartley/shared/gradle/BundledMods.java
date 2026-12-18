package com.grahambartley.shared.gradle;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class BundledMods {

  private static final String NESTED_JARS = "META-INF/jars/";
  private static final String MOD_JSON = "fabric.mod.json";

  private BundledMods() {}

  public static List<String> find(
      InputStream jar, Collection<String> packages, Collection<String> modIds) throws IOException {
    List<String> found = new ArrayList<>();
    scan(new ZipInputStream(jar), "", packages, modIds, found);
    return found;
  }

  private static void scan(
      ZipInputStream zip,
      String location,
      Collection<String> packages,
      Collection<String> modIds,
      List<String> found)
      throws IOException {
    ZipEntry entry;
    while ((entry = zip.getNextEntry()) != null) {
      String name = entry.getName();
      String path = location + name;
      if (packages.stream().anyMatch(name::startsWith)) {
        found.add(path);
      } else if (name.equals(MOD_JSON) && !location.isEmpty()) {
        String modId = modId(zip.readAllBytes(), path);
        if (modIds.contains(modId)) {
          found.add(path + " (mod id " + modId + ")");
        }
      } else if (name.startsWith(NESTED_JARS) && name.endsWith(".jar")) {
        scan(
            new ZipInputStream(new ByteArrayInputStream(zip.readAllBytes())),
            path + "!/",
            packages,
            modIds,
            found);
      }
    }
  }

  private static String modId(byte[] json, String path) {
    try {
      JsonElement root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8));
      if (root.isJsonObject() && root.getAsJsonObject().has("id")) {
        return root.getAsJsonObject().get("id").getAsString();
      }
    } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
      throw new IllegalStateException(path + " is not a readable fabric.mod.json", e);
    }
    throw new IllegalStateException(path + " has no mod id");
  }
}
