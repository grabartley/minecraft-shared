package com.grahambartley.shared.guns.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceFinder;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public record DataFiles(String name, Consumer<String> problems) {

  public Map<Identifier, JsonElement> json(final ResourceManager manager, final String directory) {
    final ResourceFinder finder = ResourceFinder.json(directory);
    final Map<Identifier, JsonElement> files = new LinkedHashMap<>();
    for (final Map.Entry<Identifier, Resource> file : finder.findResources(manager).entrySet()) {
      final Identifier id = finder.toResourceId(file.getKey());
      try (Reader reader = file.getValue().getReader()) {
        files.put(id, JsonParser.parseReader(reader));
      } catch (IOException | RuntimeException error) {
        skipped(id, error.getMessage());
      }
    }
    return files;
  }

  public <T> Map<Identifier, T> decoded(
      final Map<Identifier, JsonElement> files, final Codec<T> codec) {
    final Map<Identifier, T> decoded = new LinkedHashMap<>();
    files.forEach(
        (id, json) -> {
          final DataResult<T> result = codec.parse(JsonOps.INSTANCE, json);
          result.error().ifPresent(error -> skipped(id, error.message()));
          result.result().ifPresent(value -> decoded.put(id, value));
        });
    return decoded;
  }

  private void skipped(final Identifier id, final String error) {
    problems.accept("Skipped " + name + " " + id + ": " + error);
  }
}
