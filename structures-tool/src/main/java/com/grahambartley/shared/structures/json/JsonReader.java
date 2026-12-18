package com.grahambartley.shared.structures.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonReader {

  private JsonReader() {}

  public static Object read(final Path file) {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      return value(JsonParser.parseReader(reader));
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> object(final Path file) {
    return (Map<String, Object>) read(file);
  }

  public static Object parse(final String text) {
    return value(JsonParser.parseString(text));
  }

  private static Object value(final JsonElement element) {
    if (element.isJsonNull()) {
      return null;
    }
    if (element.isJsonObject()) {
      final Map<String, Object> map = new LinkedHashMap<>();
      for (final Map.Entry<String, JsonElement> entry : ((JsonObject) element).entrySet()) {
        map.put(entry.getKey(), value(entry.getValue()));
      }
      return map;
    }
    if (element.isJsonArray()) {
      final List<Object> list = new ArrayList<>();
      for (final JsonElement item : (JsonArray) element) {
        list.add(value(item));
      }
      return list;
    }
    final JsonPrimitive primitive = element.getAsJsonPrimitive();
    if (primitive.isBoolean()) {
      return primitive.getAsBoolean();
    }
    if (primitive.isString()) {
      return primitive.getAsString();
    }
    final String literal = primitive.getAsString();
    if (literal.contains(".") || literal.contains("e") || literal.contains("E")) {
      return Double.parseDouble(literal);
    }
    return Long.parseLong(literal);
  }
}
