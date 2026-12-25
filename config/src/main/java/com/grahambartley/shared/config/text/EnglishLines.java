package com.grahambartley.shared.config.text;

import com.google.gson.JsonParseException;
import com.grahambartley.shared.config.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

final class EnglishLines {

  private static final String FILE = "lang/" + Language.DEFAULT_LANGUAGE + ".json";

  private final Map<String, String> owned = new HashMap<>();
  private final Map<String, String> reworded = new HashMap<>();

  static EnglishLines ofInstalledMods() {
    final EnglishLines lines = new EnglishLines();
    for (final ModContainer mod : FabricLoader.getInstance().getAllMods()) {
      final String id = mod.getMetadata().getId();
      if (!id.equals(Identifier.DEFAULT_NAMESPACE)) {
        lines.add(id, mod.getRootPaths());
      }
    }
    return lines;
  }

  void add(final String modId, final List<Path> roots) {
    for (final Path root : roots) {
      final Path assets = root.resolve("assets");
      if (!Files.isDirectory(assets)) {
        continue;
      }
      try (DirectoryStream<Path> namespaces = Files.newDirectoryStream(assets)) {
        for (final Path namespace : namespaces) {
          final String name = namespace.getFileName().toString().replace("/", "");
          read(namespace.resolve(FILE), name.equals(modId) ? owned : reworded);
        }
      } catch (IOException error) {
        Config.LOGGER.warn("Could not list the lang files of {}", modId, error);
      }
    }
  }

  Optional<String> line(final String key) {
    return Optional.ofNullable(reworded.getOrDefault(key, owned.get(key)));
  }

  private static void read(final Path file, final Map<String, String> lines) {
    if (!Files.isRegularFile(file)) {
      return;
    }
    try (InputStream stream = Files.newInputStream(file)) {
      Language.load(stream, lines::put);
    } catch (IOException | JsonParseException error) {
      Config.LOGGER.warn("Could not read {}", file, error);
    }
  }
}
