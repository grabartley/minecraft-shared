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

  @ParameterizedTest
  @CsvSource({
    "0.12, 0.12",
    "0.1, 0.1",
    "1.0, 1.0",
    "2.5, 2.5",
    "100.0, 100.0",
    "-0.25, -0.25",
    "0.0001, 0.0001",
    "0.00001, 1e-05",
    "1e16, 1e+16",
    "123456789012345.0, 123456789012345.0",
    "1.5e-07, 1.5e-07"
  })
  void matchesPythonRepr(final double value, final String python) {
    assertEquals(python, JsonWriter.compact(value));
  }

  @ParameterizedTest
  @CsvSource({"0.0, 0.0", "-0.0, -0.0"})
  void keepsTheSignOfZero(final double value, final String python) {
    assertEquals(python, JsonWriter.compact(value));
  }
}
