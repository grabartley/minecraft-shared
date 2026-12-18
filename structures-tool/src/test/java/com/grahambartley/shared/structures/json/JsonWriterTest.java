package com.grahambartley.shared.structures.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JsonWriterTest {

  @Test
  void indentsNestedObjectsAndArraysByTwoSpaces() {
    final Map<String, Object> inner = new LinkedHashMap<>();
    inner.put("y", 1);
    final Map<String, Object> root = new LinkedHashMap<>();
    root.put("a", List.of(1, "b"));
    root.put("o", inner);
    root.put("f", 0.5);
    root.put("t", true);
    assertEquals(
        "{\n  \"a\": [\n    1,\n    \"b\"\n  ],\n  \"o\": {\n    \"y\": 1\n  },\n  \"f\": 0.5,\n"
            + "  \"t\": true\n}",
        JsonWriter.indented(root));
  }

  @Test
  void writesEmptyContainersOnOneLine() {
    final Map<String, Object> root = new LinkedHashMap<>();
    root.put("l", new ArrayList<>());
    root.put("m", new LinkedHashMap<>());
    assertEquals("{\n  \"l\": [],\n  \"m\": {}\n}", JsonWriter.indented(root));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {"plain|\"plain\"", "café|\"caf\\u00e9\"", "a\"b|\"a\\\"b\"", "a\\b|\"a\\\\b\""})
  void escapesStringsLikeEnsureAscii(final String text, final String json) {
    assertEquals(json, JsonWriter.indented(text));
  }

  @Test
  void escapesControlCharacters() {
    assertEquals("\"\\n\\t\\u0001\"", JsonWriter.indented("\n\t\u0001"));
  }

  @Test
  void writesNullAsNull() {
    final List<Object> list = new ArrayList<>();
    list.add(null);
    assertEquals("[\n  null\n]", JsonWriter.indented(list));
  }

  @Test
  void rejectsValuesJsonCannotHold() {
    assertThrows(IllegalArgumentException.class, () -> JsonWriter.indented(new Object()));
  }

  private static Map<String, Object> sample() {
    final Map<String, Object> inner = new LinkedHashMap<>();
    inner.put("b", null);
    final List<Object> list = new ArrayList<>();
    list.add(1L);
    list.add(2.5);
    list.add(inner);
    final Map<String, Object> root = new LinkedHashMap<>();
    root.put("a", list);
    root.put("c", "caf\u00e9");
    root.put("d", new LinkedHashMap<>());
    root.put("e", new ArrayList<>());
    root.put("f", true);
    root.put("g", 16.0);
    return root;
  }

  @Test
  void compactMatchesPythonSeparatorsWithoutSpaces() {
    assertEquals(
        "{\"a\":[1,2.5,{\"b\":null}],\"c\":\"caf\\u00e9\",\"d\":{},\"e\":[],\"f\":true,\"g\":16.0}",
        JsonWriter.compact(sample()));
  }

  @Test
  void spacedMatchesPythonDefaultSeparators() {
    assertEquals(
        "{\"a\": [1, 2.5, {\"b\": null}], \"c\": \"caf\\u00e9\", \"d\": {}, \"e\": [], \"f\": true,"
            + " \"g\": 16.0}",
        JsonWriter.spaced(sample()));
  }
}
