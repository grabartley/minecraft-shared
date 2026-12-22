package com.grahambartley.shared.config.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StoredConfigTest {

  @TempDir Path dir;

  private final TestSpecs specs = new TestSpecs();
  private final List<Integer> heard = new ArrayList<>();
  private final DeclaredSetting<Integer> size =
      DeclaredSetting.integer("size", 3, 1, 9).onChange(heard::add);
  private final DeclaredSpec sized = DeclaredSpec.builder("sized").section("pack", size).build();

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  private StoredConfig sizedStore() {
    return StoredConfig.load(
        new ConfigFile(
            dir.resolve("sized.json"),
            sized.worldSections(),
            1,
            Optional.empty(),
            List.of(),
            dir,
            Clock.systemUTC()));
  }

  private EditOutcome editSize(final StoredConfig stored, final int value) {
    return stored.edit(sized.worldSettings(), Map.of(size, value), "reason.could_not_save");
  }

  private ConfigFile file() {
    return new ConfigFile(
        dir.resolve("config.json"),
        specs.spec.worldSections(),
        1,
        Optional.empty(),
        List.of(),
        dir,
        Clock.systemUTC());
  }

  @Test
  @DisplayName("loading a missing file writes the defaults")
  void writesDefaults() {
    final StoredConfig stored = StoredConfig.load(file());
    assertTrue(Files.exists(dir.resolve("config.json")));
    assertEquals(40, stored.values().get(specs.delay));
    assertFalse(stored.locked());
  }

  @Test
  @DisplayName("a commit saves and becomes the current values")
  void commits() throws IOException {
    final StoredConfig stored = StoredConfig.load(file());
    stored.commit(stored.values().with(specs.delay, 90));
    assertEquals(90, stored.values().get(specs.delay));
    assertEquals(90, StoredConfig.load(file()).values().get(specs.delay));
  }

  @Test
  @DisplayName("a file from a newer version is never overwritten")
  void locked() throws IOException {
    final String newer = "{\"schemaVersion\": 5, \"general\": {\"delay\": 3}}";
    Files.writeString(dir.resolve("config.json"), newer);
    final StoredConfig stored = StoredConfig.load(file());
    assertTrue(stored.locked());
    assertThrows(IOException.class, () -> stored.commit(stored.values()));
    assertEquals(newer, Files.readString(dir.resolve("config.json")));
  }

  @Test
  @DisplayName("an accepted edit saves, becomes current and runs the change listeners")
  void editAccepted() {
    final StoredConfig stored = sizedStore();
    final EditOutcome outcome = editSize(stored, 5);
    assertEquals(List.of(size), ((EditOutcome.Accepted) outcome).changed());
    assertEquals(5, stored.values().get(size));
    assertEquals(5, sizedStore().values().get(size));
    assertEquals(List.of(5), heard);
  }

  @Test
  @DisplayName("an edit to the current value changes nothing and runs no listener")
  void editUnchanged() {
    final StoredConfig stored = sizedStore();
    final EditOutcome outcome = editSize(stored, 3);
    assertTrue(((EditOutcome.Accepted) outcome).changed().isEmpty());
    assertTrue(heard.isEmpty());
  }

  @Test
  @DisplayName("an out of range edit is refused and nothing changes")
  void editRefused() {
    final StoredConfig stored = sizedStore();
    final EditOutcome outcome = editSize(stored, 20);
    assertTrue(((EditOutcome.Rejected) outcome).reason().getString().endsWith(": Must be 1 to 9"));
    assertEquals(3, stored.values().get(size));
    assertTrue(heard.isEmpty());
  }

  @Test
  @DisplayName("an edit to a file from a newer version is refused")
  void editLocked() throws IOException {
    Files.writeString(dir.resolve("sized.json"), "{\"schemaVersion\": 5}");
    final EditOutcome outcome = editSize(sizedStore(), 5);
    assertEquals(
        "The settings file was saved by a newer version and is read only",
        ((EditOutcome.Rejected) outcome).reason().getString());
    assertTrue(heard.isEmpty());
  }

  @Test
  @DisplayName("an edit that cannot be saved is refused with the given reason and nothing changes")
  void editNotSaved() throws IOException {
    final StoredConfig stored = sizedStore();
    Files.delete(dir.resolve("sized.json"));
    Files.createDirectories(dir.resolve("sized.json").resolve("blocker"));
    final EditOutcome outcome = editSize(stored, 5);
    assertEquals(
        "The settings file could not be saved",
        ((EditOutcome.Rejected) outcome).reason().getString());
    assertEquals(3, stored.values().get(size));
    assertTrue(heard.isEmpty());
  }
}
