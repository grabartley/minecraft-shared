package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.client.api.ScreenLink;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenLinksTest {

  private static DeclaredSpec spec(final String modId) {
    return DeclaredSpec.builder(modId)
        .clientSection("general", DeclaredSetting.bool("enabled", true))
        .build();
  }

  @Test
  @DisplayName("a mod's links show in the order it registered them, and only on its own screen")
  void order() {
    final DeclaredSpec linked = spec("linked");
    ScreenLink.register(linked, "linked.second", parent -> parent);
    ScreenLink.register(linked, "linked.first", parent -> parent);
    assertEquals(
        List.of("linked.second", "linked.first"),
        ScreenLinks.of(linked).stream().map(ScreenLinks.Link::langKey).toList());
    assertEquals(List.of(), ScreenLinks.of(spec("plain")));
  }

  @Test
  @DisplayName("a link needs a label, a description and the text on its button")
  void missingLangKeys() {
    assertEquals(
        List.of("m.link.description", "m.link.button"),
        ScreenLink.missingLangKeys("m.link", List.of("m.link", "m.other.button")));
    assertEquals(
        List.of(),
        ScreenLink.missingLangKeys(
            "m.link", List.of("m.link", "m.link.description", "m.link.button")));
  }

  @Test
  @DisplayName("a mod cannot register the same link twice")
  void refusesARepeat() {
    final DeclaredSpec linked = spec("repeated");
    ScreenLink.register(linked, "repeated.link", parent -> parent);
    assertThrows(
        IllegalArgumentException.class,
        () -> ScreenLink.register(linked, "repeated.link", parent -> parent));
  }
}
