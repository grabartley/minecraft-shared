package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigDraftTest {

  private final TestSpecs specs = new TestSpecs();
  private final SettingValues client = SettingValues.defaults(specs.spec.clientSettings());
  private final SettingValues world = SettingValues.defaults(specs.spec.worldSettings());

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  private ConfigDraft draft(final boolean worldEditable) {
    return new ConfigDraft(specs.spec, client, world, worldEditable);
  }

  @Test
  @DisplayName("edits are split into client and world changes, and setting a value back drops it")
  void splitsChanges() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.particles, false);
    draft.set(specs.delay, 80);
    assertEquals(Map.of(specs.particles, false), draft.clientChanges());
    assertEquals(Map.of(specs.delay, 80), draft.worldChanges());
    draft.set(specs.delay, 40);
    assertEquals(Map.of(), draft.worldChanges());
  }

  @Test
  @DisplayName("a player who cannot edit can still change their own client settings")
  void readOnlyWorld() {
    final ConfigDraft draft = draft(false);
    draft.set(specs.delay, 80);
    draft.set(specs.particles, false);
    assertTrue(draft.worldChanges().isEmpty());
    assertFalse(draft.clientChanges().isEmpty());
    assertFalse(draft.editable(specs.delay));
    assertFalse(draft.editable(specs.secret));
  }

  @Test
  @DisplayName("losing edit rights drops world edits already made")
  void losesRights() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.delay, 80);
    draft.worldEditable(false);
    assertTrue(draft.worldChanges().isEmpty());
    assertEquals(40, draft.get(specs.delay));
  }

  @Test
  @DisplayName("typed text that does not parse is a problem and blocks the value")
  void unreadable() {
    final ConfigDraft draft = draft(true);
    draft.type(specs.radius, "12a");
    assertEquals(Optional.of("12a"), draft.typed(specs.radius));
    assertEquals(
        "Must be a number", draft.problem(specs.radius).orElseThrow().reason().getString());
    assertTrue(draft.edited(specs.radius));
    draft.type(specs.radius, "99999999999");
    assertEquals(
        "Must be 1 to 10000 blocks",
        draft.problem(specs.radius).orElseThrow().reason().getString());
    draft.type(specs.radius, "64");
    assertTrue(draft.problems().isEmpty());
    assertEquals(64, draft.get(specs.radius));
  }

  @Test
  @DisplayName(
      "an out of range or rule-breaking value is a problem with the same words as commands")
  void problems() {
    final ConfigDraft draft = draft(true);
    draft.type(specs.radius, "20000");
    assertEquals(
        "Must be 1 to 10000 blocks",
        draft.problem(specs.radius).orElseThrow().reason().getString());
    draft.type(specs.radius, "20");
    draft.set(specs.low, 9);
    assertEquals("test.reason.order", draft.problem(specs.high).orElseThrow().reason().getString());
    draft.set(specs.high, 10);
    assertTrue(draft.problems().isEmpty());
  }

  @Test
  @DisplayName("reset puts every editable setting back to its default without saving")
  void reset() {
    final ConfigDraft draft =
        new ConfigDraft(
            specs.spec, client.with(specs.volume, 0.5), world.with(specs.delay, 90), true);
    draft.reset();
    assertEquals(Map.of(specs.volume, 1.0), draft.clientChanges());
    assertEquals(Map.of(specs.delay, 40), draft.worldChanges());
  }

  @Test
  @DisplayName("a live change from the server shows unless the player edited that row")
  void rebase() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.delay, 80);
    draft.rebase(client, world.with(specs.delay, 80).with(specs.enabled, false));
    assertEquals(80, draft.get(specs.delay));
    assertFalse(draft.edited(specs.delay));
    assertEquals(false, draft.get(specs.enabled));
    assertTrue(draft.worldChanges().isEmpty());
  }

  @Test
  @DisplayName("an edit the server did not touch survives a live change to another row")
  void rebaseKeepsOtherEdits() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.delay, 80);
    draft.rebase(client, world.with(specs.enabled, false));
    assertEquals(80, draft.get(specs.delay));
    assertTrue(draft.edited(specs.delay));
    assertEquals(false, draft.get(specs.enabled));
    assertEquals(Map.of(specs.delay, 80), draft.worldChanges());
  }
}
