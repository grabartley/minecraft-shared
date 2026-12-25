package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public record JsonPath(List<String> segments) {

  static final Pattern KEY = Pattern.compile("[^.\\s]+(\\.[^.\\s]+)*");
  static final Pattern SECTION_KEY = Pattern.compile("|" + KEY);

  public JsonPath {
    segments = List.copyOf(segments);
    if (segments.isEmpty()) {
      throw new IllegalArgumentException("A JSON path needs at least one key");
    }
  }

  public static JsonPath of(final String sectionKey, final String key) {
    final List<String> segments = new ArrayList<>();
    if (!sectionKey.isEmpty()) {
      segments.addAll(List.of(sectionKey.split("\\.")));
    }
    segments.addAll(List.of(key.split("\\.")));
    return new JsonPath(segments);
  }

  public Optional<JsonElement> get(final JsonObject root) {
    JsonObject holder = root;
    for (final String segment : segments.subList(0, segments.size() - 1)) {
      final JsonElement next = holder.get(segment);
      if (next == null || !next.isJsonObject()) {
        return Optional.empty();
      }
      holder = next.getAsJsonObject();
    }
    return Optional.ofNullable(holder.get(segments.getLast()));
  }

  public void put(final JsonObject root, final JsonElement value) {
    JsonObject holder = root;
    for (final String segment : segments.subList(0, segments.size() - 1)) {
      final JsonElement next = holder.get(segment);
      if (next == null || !next.isJsonObject()) {
        final JsonObject created = new JsonObject();
        holder.add(segment, created);
        holder = created;
      } else {
        holder = next.getAsJsonObject();
      }
    }
    holder.add(segments.getLast(), value);
  }

  public boolean within(final JsonPath other) {
    return segments.size() < other.segments.size()
        && other.segments.subList(0, segments.size()).equals(segments);
  }

  public boolean overlaps(final JsonPath other) {
    return equals(other) || within(other) || other.within(this);
  }

  @Override
  public String toString() {
    return String.join(".", segments);
  }
}
