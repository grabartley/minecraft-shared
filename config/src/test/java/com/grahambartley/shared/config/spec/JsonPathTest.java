package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JsonPathTest {

  @Test
  @DisplayName("an empty section key puts the setting at the top, a dotted one nests it")
  void of() {
    assertEquals(List.of("x"), JsonPath.of("", "x").segments());
    assertEquals(List.of("a", "b", "x"), JsonPath.of("a.b", "x").segments());
    assertEquals("a.b.x", JsonPath.of("a.b", "x").toString());
    assertThrows(IllegalArgumentException.class, () -> new JsonPath(List.of()));
  }

  @Test
  @DisplayName("get walks the objects and finds nothing through a missing or non-object step")
  void get() {
    final JsonObject root =
        JsonParser.parseString("{\"a\": {\"b\": {\"x\": 3}}, \"c\": 1}").getAsJsonObject();
    assertEquals(Optional.of(new JsonPrimitive(3)), JsonPath.of("a.b", "x").get(root));
    assertEquals(Optional.empty(), JsonPath.of("a.z", "x").get(root));
    assertEquals(Optional.empty(), JsonPath.of("c", "x").get(root));
  }

  @Test
  @DisplayName("put makes the objects on the way and keeps what is already there")
  void put() {
    final JsonObject root = new JsonObject();
    JsonPath.of("a.b", "x").put(root, new JsonPrimitive(1));
    JsonPath.of("a.b", "y").put(root, new JsonPrimitive(2));
    JsonPath.of("", "z").put(root, new JsonPrimitive(3));
    assertEquals(JsonParser.parseString("{\"a\": {\"b\": {\"x\": 1, \"y\": 2}}, \"z\": 3}"), root);
  }

  @Test
  @DisplayName("a path is within another only when it is a strict prefix of it")
  void within() {
    assertTrue(new JsonPath(List.of("a")).within(JsonPath.of("a.b", "x")));
    assertFalse(JsonPath.of("a.b", "x").within(JsonPath.of("a.b", "x")));
    assertFalse(new JsonPath(List.of("b")).within(JsonPath.of("a.b", "x")));
  }

  @Test
  @DisplayName("two paths overlap when they are the same or one is within the other")
  void overlaps() {
    final JsonPath path = JsonPath.of("a", "b");
    assertTrue(path.overlaps(JsonPath.of("a", "b")));
    assertTrue(path.overlaps(JsonPath.of("a", "b.c")));
    assertTrue(JsonPath.of("a", "b.c").overlaps(path));
    assertFalse(path.overlaps(JsonPath.of("a", "bc")));
  }

  @Test
  @DisplayName("a dotted setting key nests under its section")
  void dottedKey() {
    final JsonPath path = JsonPath.of("locks", "pickDurations.gold");
    final JsonObject root = new JsonObject();
    path.put(root, new JsonPrimitive(40));
    assertEquals(List.of("locks", "pickDurations", "gold"), path.segments());
    assertEquals(JsonParser.parseString("{\"locks\": {\"pickDurations\": {\"gold\": 40}}}"), root);
    assertEquals(Optional.of(new JsonPrimitive(40)), path.get(root));
  }
}
