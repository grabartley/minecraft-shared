package com.grahambartley.shared.datafiles.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceFinder;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public record DataFiles(String name, Consumer<String> problems) {

  public <T> Map<Identifier, T> read(
      final ResourceManager manager, final String directory, final Codec<T> codec) {
    final ResourceFinder finder = ResourceFinder.json(directory);
    final Map<Identifier, T> values = new LinkedHashMap<>();
    finder
        .findAllResources(manager)
        .forEach(
            (path, copies) -> {
              final Identifier id = finder.toResourceId(path);
              topmostGood(id, copies, codec).ifPresent(value -> values.put(id, value));
            });
    return values;
  }

  public Map<Identifier, JsonElement> json(final ResourceManager manager, final String directory) {
    final ResourceFinder finder = ResourceFinder.json(directory);
    final Map<Identifier, JsonElement> files = new LinkedHashMap<>();
    finder
        .findResources(manager)
        .forEach(
            (path, file) -> {
              final Identifier id = finder.toResourceId(path);
              parsed(file)
                  .ifError(error -> skipped(id.toString(), error.message()))
                  .ifSuccess(json -> files.put(id, json));
            });
    return files;
  }

  public <T> Map<Identifier, T> decoded(
      final Map<Identifier, JsonElement> files, final Codec<T> codec) {
    final Map<Identifier, T> decoded = new LinkedHashMap<>();
    files.forEach(
        (id, json) ->
            decoded(json, codec)
                .ifError(error -> skipped(id.toString(), error.message()))
                .ifSuccess(value -> decoded.put(id, value)));
    return decoded;
  }

  private <T> Optional<T> topmostGood(
      final Identifier id, final List<Resource> copies, final Codec<T> codec) {
    for (final Resource copy : copies.reversed()) {
      final DataResult<T> value = parsed(copy).flatMap(json -> decoded(json, codec));
      if (value.isSuccess()) {
        return value.result();
      }
      value.ifError(error -> skipped(id + " in " + copy.getPackId(), error.message()));
    }
    return Optional.empty();
  }

  private static DataResult<JsonElement> parsed(final Resource file) {
    try (Reader reader = file.getReader()) {
      return DataResult.success(JsonParser.parseReader(reader));
    } catch (IOException | RuntimeException error) {
      return DataResult.error(error::getMessage);
    }
  }

  private static <T> DataResult<T> decoded(final JsonElement json, final Codec<T> codec) {
    try {
      return codec.parse(JsonOps.INSTANCE, json);
    } catch (RuntimeException error) {
      return DataResult.error(error::toString);
    }
  }

  private void skipped(final String file, final String error) {
    problems.accept("Skipped " + name + " " + file + ": " + error);
  }
}
