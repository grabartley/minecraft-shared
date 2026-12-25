package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigDraftTest {

  private final TestSpecs specs = new TestSpecs();
  private final SettingValues client = SettingValues.defaults(specs.spec.clientSettings());
  private final SettingValues world = SettingValues.defaults(specs.spec.worldSettings());

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  private ConfigDraft draft(final boolean worldEditable) {
    return new ConfigDraft(specs.spec, List.of(), spec -> client, world, worldEditable);
  }

  @Test
  @DisplayName("edits are split into client and world changes, and setting a value back drops it")
  void splitsChanges() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.particles, false);
    draft.set(specs.delay, 80);
    assertEquals(Map.of(specs.particles, false), draft.clientChanges(specs.spec));
    assertEquals(Map.of(specs.delay, 80), draft.worldChanges());
    draft.set(specs.delay, 40);
    assertEquals(Map.of(), draft.worldChanges());
  }

  @Test
  @DisplayName("the saved value stays readable after an edit and a reset")
  void savedValue() {
    final SettingValues saved = client.with(specs.volume, 0.5);
    final ConfigDraft draft =
        new ConfigDraft(specs.spec, List.of(), spec -> saved, world.with(specs.delay, 60), true);
    draft.set(specs.volume, 2.0);
    draft.set(specs.delay, 80);
    assertEquals(0.5, draft.saved(specs.volume));
    assertEquals(60, draft.saved(specs.delay));
    draft.reset();
    assertEquals(0.5, draft.saved(specs.volume));
    assertEquals(60, draft.saved(specs.delay));
  }

  @Test
  @DisplayName("a player who cannot edit can still change their own client settings")
  void readOnlyWorld() {
    final ConfigDraft draft = draft(false);
    draft.set(specs.delay, 80);
    draft.set(specs.particles, false);
    assertTrue(draft.worldChanges().isEmpty());
    assertFalse(draft.clientChanges(specs.spec).isEmpty());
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
            specs.spec,
            List.of(),
            spec -> client.with(specs.volume, 0.5),
            world.with(specs.delay, 90),
            true);
    draft.reset();
    assertEquals(Map.of(specs.volume, 1.0), draft.clientChanges(specs.spec));
    assertEquals(Map.of(specs.delay, 40), draft.worldChanges());
  }

  @Test
  @DisplayName("a live change from the server shows unless the player edited that row")
  void rebase() {
    final ConfigDraft draft = draft(true);
    draft.set(specs.delay, 80);
    draft.rebase(spec -> client, world.with(specs.delay, 80).with(specs.enabled, false));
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
    draft.rebase(spec -> client, world.with(specs.enabled, false));
    assertEquals(80, draft.get(specs.delay));
    assertTrue(draft.edited(specs.delay));
    assertEquals(false, draft.get(specs.enabled));
    assertEquals(Map.of(specs.delay, 80), draft.worldChanges());
  }

  private ConfigDraft withModule(final TestSpecs module, final StoredConfig... files) {
    return new ConfigDraft(
        specs.spec,
        List.of(module.spec),
        spec -> spec == specs.spec ? files[0].values() : files[1].values(),
        world,
        true);
  }

  private static StoredConfig file(final TestSpecs specs, final Path dir) {
    return StoredConfig.load(ConfigFile.client(specs.spec, dir));
  }

  private static JsonObject saved(final TestSpecs specs, final Path dir) throws IOException {
    return JsonParser.parseString(Files.readString(dir.resolve(specs.spec.clientFile())))
        .getAsJsonObject()
        .getAsJsonObject("visuals");
  }

  @Test
  @DisplayName(
      "a module's client sections follow the mod's own and its world sections are left out")
  void moduleSections() {
    final TestSpecs module = new TestSpecs("module");
    final ConfigDraft draft =
        new ConfigDraft(specs.spec, List.of(module.spec), spec -> client, world, true);
    assertEquals(
        List.of(
            specs.spec.clientSections().getFirst(),
            module.spec.clientSections().getFirst(),
            specs.spec.worldSections().get(0),
            specs.spec.worldSections().get(1)),
        draft.sections());
  }

  @Test
  @DisplayName("modules are shown in the order given")
  void moduleOrder() {
    final TestSpecs first = new TestSpecs("zebra");
    final TestSpecs second = new TestSpecs("apple");
    final ConfigDraft draft =
        new ConfigDraft(specs.spec, List.of(first.spec, second.spec), spec -> client, world, false);
    assertEquals(
        List.of("test_mod", "zebra", "apple"),
        draft.sections().stream()
            .filter(DeclaredSection::client)
            .map(DeclaredSection::modId)
            .toList());
  }

  @Test
  @DisplayName("settings with the same id are saved to their own mod's file")
  void savesToOwnFile(@TempDir final Path dir) throws IOException {
    final TestSpecs module = new TestSpecs("module");
    final StoredConfig ownFile = file(specs, dir);
    final StoredConfig moduleFile = file(module, dir);
    final ConfigDraft draft = withModule(module, ownFile, moduleFile);
    draft.set(specs.volume, 0.5);
    draft.set(module.particles, false);
    assertEquals(true, draft.get(specs.particles));

    assertEquals(
        Optional.empty(),
        draft.saveClient(
            (spec, changes) ->
                (spec == specs.spec ? ownFile : moduleFile)
                    .edit(spec.clientSettings(), changes, "unused")));

    assertEquals(
        JsonParser.parseString("{\"particles\": true, \"volume\": 0.5}"), saved(specs, dir));
    assertEquals(
        JsonParser.parseString("{\"particles\": false, \"volume\": 1.0}"), saved(module, dir));
  }

  @Test
  @DisplayName("a module file that cannot be saved names the module and keeps only its own edits")
  void refusedSave() {
    final TestSpecs module = new TestSpecs("module");
    final AtomicReference<SettingValues> own = new AtomicReference<>(client);
    final Function<DeclaredSpec, SettingValues> bases =
        spec -> spec == specs.spec ? own.get() : client;
    final ConfigDraft draft =
        new ConfigDraft(specs.spec, List.of(module.spec), bases, world, false);
    draft.set(specs.volume, 0.5);
    draft.set(module.volume, 1.5);

    final Optional<Text> refused =
        draft.saveClient(
            (spec, changes) -> {
              if (spec == module.spec) {
                return new EditOutcome.Rejected(Text.literal("locked"));
              }
              own.set(client.withRaw(changes));
              return new EditOutcome.Accepted(own.get(), List.copyOf(changes.keySet()));
            });
    draft.rebase(bases, world);

    assertEquals("config.module.title: locked", refused.orElseThrow().getString());
    assertEquals(Map.of(), draft.clientChanges(specs.spec));
    assertEquals(Map.of(module.volume, 1.5), draft.clientChanges(module.spec));
  }

  @Test
  @DisplayName("the mod's own file that cannot be saved gives only the reason")
  void refusedOwnSave() {
    final ConfigDraft draft = draft(false);
    draft.set(specs.volume, 0.5);
    assertEquals(
        "locked",
        draft
            .saveClient((spec, changes) -> new EditOutcome.Rejected(Text.literal("locked")))
            .orElseThrow()
            .getString());
  }

  @Test
  @DisplayName("reset puts a module's client settings back to that module's defaults")
  void resetsModule(@TempDir final Path dir) {
    final TestSpecs module = new TestSpecs("module");
    final StoredConfig moduleFile = file(module, dir);
    moduleFile.edit(module.spec.clientSettings(), Map.of(module.particles, false), "unused");
    final ConfigDraft draft = withModule(module, file(specs, dir), moduleFile);
    assertEquals(false, draft.get(module.particles));
    draft.reset();
    assertEquals(Map.of(module.particles, true), draft.clientChanges(module.spec));
    assertEquals(Map.of(), draft.clientChanges(specs.spec));
  }
}
