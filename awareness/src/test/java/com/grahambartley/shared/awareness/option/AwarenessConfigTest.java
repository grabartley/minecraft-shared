package com.grahambartley.shared.awareness.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AwarenessConfigTest {

  @Test
  void bothDisplaysAreOnByDefault() {
    assertTrue(AwarenessConfig.MARKERS.defaultValue());
    assertTrue(AwarenessConfig.WEDGES.defaultValue());
  }

  @Test
  void keepsTheSharedOptionNames() {
    assertEquals("awarenessMarkers", AwarenessConfig.MARKERS.key());
    assertEquals("awarenessWedges", AwarenessConfig.WEDGES.key());
  }

  @Test
  void bothAreClientOnlyAndStoredAtTheTopOfTheFile() {
    assertEquals(
        List.of(AwarenessConfig.MARKERS, AwarenessConfig.WEDGES),
        AwarenessConfig.SPEC.clientSettings());
    assertTrue(AwarenessConfig.SPEC.worldSettings().isEmpty());
    assertEquals("awarenessMarkers", AwarenessConfig.MARKERS.jsonKey());
    assertEquals("awarenessWedges", AwarenessConfig.WEDGES.jsonKey());
    assertEquals(AwarenessConfig.COMMAND_ROOT, AwarenessConfig.SPEC.clientCommandRoot());
  }
}
