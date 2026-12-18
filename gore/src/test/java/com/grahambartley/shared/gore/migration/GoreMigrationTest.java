package com.grahambartley.shared.gore.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.MinecraftBootstrapExtension;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.settings.LegacySettings;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GoreMigrationTest {

  @Test
  @DisplayName("adopting an old body attachment keeps its id and lists it with its modifiers")
  void adoptsBody() {
    final Identifier id = Identifier.of("old_mod", "adopted_body");
    final Identifier modifier = Identifier.of("old_mod", "lost_limb_speed");
    final AttachmentType<BodyState> old = GoreMigration.adoptBody(id, List.of(modifier));
    assertEquals(id, old.identifier());
    assertTrue(old.isPersistent());
    assertTrue(GoreMigration.legacyBodies().contains(old));
    assertTrue(GoreMigration.legacyModifiers().contains(modifier));
  }

  @Test
  @DisplayName("adopted settings are listed in the order they were adopted")
  void adoptsSettings() {
    GoreMigration.adoptSettings("first.json", "gore", Map.of("bleed", "bleedSeconds"));
    GoreMigration.adoptSettings("second.json", "gore", Map.of("chance", "severChance"));
    final List<String> files =
        GoreMigration.legacySettings().stream().map(LegacySettings::file).toList();
    assertTrue(files.indexOf("first.json") >= 0);
    assertTrue(files.indexOf("first.json") < files.indexOf("second.json"));
  }

  @Test
  @DisplayName("old settings naming a setting the module does not have are refused")
  void refusesUnknownSetting() {
    final Map<String, String> keys = Map.of("regrow", "regrowMinutes");
    assertThrows(
        IllegalArgumentException.class,
        () -> GoreMigration.adoptSettings("old.json", "gore", keys));
  }

  @Test
  @DisplayName("an old client level is listed with its file and key")
  void adoptsClientLevel() {
    GoreMigration.adoptClientLevel("config/old-mod.json", "goreLevel");
    assertTrue(
        GoreMigration.legacyClientLevels()
            .contains(new GoreMigration.LegacyClientLevel("config/old-mod.json", "goreLevel")));
  }
}
