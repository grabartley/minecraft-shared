package com.grahambartley.shared.structures.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonCopyTest {

  @Test
  @SuppressWarnings("unchecked")
  void copiesNestedMapsAndListsSoChangesDoNotReachTheOriginal() {
    final Map<String, Object> original =
        (Map<String, Object>) JsonReader.parse("{\"a\": {\"b\": [1, 2.5, \"c\"]}, \"d\": null}");
    final Map<String, Object> copy = JsonCopy.deep(original);
    final List<Object> inner = (List<Object>) ((Map<String, Object>) copy.get("a")).get("b");
    inner.set(0, 9L);
    assertEquals("{\"a\": {\"b\": [1, 2.5, \"c\"]}, \"d\": null}", JsonWriter.spaced(original));
    assertEquals("{\"a\": {\"b\": [9, 2.5, \"c\"]}, \"d\": null}", JsonWriter.spaced(copy));
    assertNotSame(original.get("a"), copy.get("a"));
  }

  @Test
  void returnsScalarsAsTheyAre() {
    assertEquals(3L, JsonCopy.deep(3L));
    assertEquals("s", JsonCopy.deep("s"));
  }
}
