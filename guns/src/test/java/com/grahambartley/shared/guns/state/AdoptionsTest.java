package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.api.LegacySettings;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class AdoptionsTest {

  @Test
  @DisplayName("adopting an old component registers it under its old id and lists it")
  void adoptsComponent() {
    final Identifier id = Identifier.of("old_mod", "adopted_gun");
    Adoptions.component(id);
    assertTrue(Adoptions.components().contains(Registries.DATA_COMPONENT_TYPE.get(id)));
  }

  @Test
  @DisplayName("an id some other code already registered cannot be adopted")
  void refusesTakenId() {
    final Identifier taken = Identifier.ofVanilla("damage");
    assertThrows(IllegalStateException.class, () -> Adoptions.component(taken));
  }

  @Test
  @DisplayName("adopted settings are listed in the order they were adopted")
  void adoptsSettings() {
    final LegacySettings first = new LegacySettings("first.json", "gear", Map.of());
    final LegacySettings second = new LegacySettings("second.json", "gear", Map.of());
    Adoptions.settings(first);
    Adoptions.settings(second);
    final var listed = Adoptions.settings();
    assertTrue(listed.indexOf(first) >= 0 && listed.indexOf(first) < listed.indexOf(second));
  }
}
