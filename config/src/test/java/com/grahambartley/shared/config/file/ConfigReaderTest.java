package com.grahambartley.shared.config.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.TestSpecs.Mode;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigReaderTest {

  private static final String ORDER = "reason.order";

  private final TestSpecs specs = new TestSpecs();
  private final DeclaredSetting<Integer> min = DeclaredSetting.integer("min", 1, 0, 10);
  private final DeclaredSetting<Integer> max = DeclaredSetting.integer("max", 9, 0, 10);
  private final Predicate<ConfigValues> ordered = values -> values.get(min) <= values.get(max);
  private final UnaryOperator<ConfigValues> lowerMin =
      values -> values.with(min, Math.min(values.get(min), values.get(max)));

  private static JsonObject json(final String text) {
    return JsonParser.parseString(text).getAsJsonObject();
  }

  @Test
  @DisplayName("every kind is read from its section and key")
  void readsEveryKind() {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    final SettingValues values =
        reader.read(
            json(
                "{\"general\": {\"enabled\": false, \"delay\": 5, \"low\": 1, \"high\": 9,"
                    + " \"chance\": 50, \"mode\": \"everyone\", \"items\": [\"stone\"],"
                    + " \"blocks\": {\"chest\": true}, \"secret\": true}, \"world\": {\"radius\": 4}}"));
    assertEquals(false, values.get(specs.enabled));
    assertEquals(5, values.get(specs.delay));
    assertEquals(50.0, values.get(specs.chance));
    assertEquals(Mode.EVERYONE, values.get(specs.mode));
    assertEquals(List.of(Identifier.ofVanilla("stone")), values.get(specs.items));
    assertEquals(Map.of(Identifier.ofVanilla("chest"), true), values.get(specs.blocks));
    assertEquals(true, values.get(specs.secret));
    assertEquals(4, values.get(specs.radius));
    assertFalse(reader.changed());
    assertTrue(reader.warnings().isEmpty());
  }

  @Test
  @DisplayName("a missing key takes its default and marks the file for a rewrite without a warning")
  void missingKey() {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    assertEquals(40, reader.read(json("{}")).get(specs.delay));
    assertTrue(reader.changed());
    assertTrue(reader.warnings().isEmpty());
  }

  static Stream<Arguments> repairedValues() {
    return Stream.of(
        Arguments.of(
            "{\"delay\": \"soon\"}",
            40,
            90.0,
            "Setting 'general.delay' cannot be read, so it uses its default, 40"),
        Arguments.of(
            "{\"delay\": 99999}",
            600,
            90.0,
            "Setting 'general.delay' was 99999, so it was brought to 600"),
        Arguments.of(
            "{\"chance\": 50.4}",
            40,
            50.5,
            "Setting 'general.chance' was 50.4, so it was brought to 50.5"));
  }

  @ParameterizedTest
  @MethodSource("repairedValues")
  @DisplayName(
      "a wrong type, a number out of range and a decimal off its step are repaired and logged")
  void repairsValues(
      final String general, final int delay, final double chance, final String warning) {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    final SettingValues values = reader.read(json("{\"general\": " + general + "}"));
    assertEquals(delay, values.get(specs.delay));
    assertEquals(chance, values.get(specs.chance));
    assertTrue(reader.changed());
    assertEquals(List.of(warning), reader.warnings());
  }

  @Test
  @DisplayName("an id with nothing after its colon is dropped and logged, and the rest is kept")
  void dropsNamelessIds() {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    final SettingValues values =
        reader.read(
            json(
                "{\"general\": {\"items\": [\"stone\", \"minecraft:\"],"
                    + " \"blocks\": {\"chest\": true, \"minecraft:\": true}}}"));
    assertEquals(List.of(Identifier.ofVanilla("stone")), values.get(specs.items));
    assertEquals(Map.of(Identifier.ofVanilla("chest"), true), values.get(specs.blocks));
    assertTrue(reader.changed());
    assertTrue(reader.warnings().stream().anyMatch(w -> w.contains("general.items")));
    assertTrue(reader.warnings().stream().anyMatch(w -> w.contains("general.blocks")));
  }

  static Stream<Arguments> allowLists() {
    return Stream.of(
        Arguments.of(
            "[\"torch\", \"Not Valid\"]",
            "torch",
            "Dropped unusable entries of 'general.allowed': \"Not Valid\""),
        unreadable("[\"minecraft:\"]"),
        unreadable("[\"Not Valid\", 1]"),
        unreadable("[\"all\"]"),
        unreadable("\"minecraft:torch\""),
        unreadable("null"));
  }

  private static Arguments unreadable(final String json) {
    return Arguments.of(
        json,
        "gb_config:nothing",
        "Setting 'general.allowed' was "
            + JsonParser.parseString(json)
            + ", which cannot be read, so it was brought to gb_config:nothing");
  }

  @ParameterizedTest
  @MethodSource("allowLists")
  @DisplayName("an allow list keeps what it can read, and allows nothing when it can read nothing")
  void allowListEntries(final String json, final String allowed, final String warning) {
    final DeclaredSetting<List<Identifier>> setting =
        DeclaredSetting.identifierAllowList("allowed", RegistryKeys.ITEM, List.of());
    final DeclaredSpec spec = DeclaredSpec.builder("m").section("general", setting).build();
    final ConfigReader reader = new ConfigReader(spec.worldSections());
    final SettingValues values = reader.read(json("{\"general\": {\"allowed\": " + json + "}}"));
    assertEquals(List.of(Identifier.of(allowed)), values.get(setting));
    assertTrue(reader.changed());
    assertEquals(List.of(warning), reader.warnings());
  }

  @Test
  @DisplayName("the old key of a moved setting is dropped without a warning")
  void movedKeyIsQuiet() {
    final DeclaredSetting<Integer> radius =
        DeclaredSetting.integer("radius", 16, 1, 64).moved("old", "range");
    final DeclaredSpec spec = DeclaredSpec.builder("m").section("area", radius).build();
    final ConfigReader reader = new ConfigReader(spec.worldSections());
    reader.read(json("{\"old\": {\"range\": 30}, \"area\": {\"radius\": 20}}"));
    assertTrue(reader.changed());
    assertTrue(reader.warnings().isEmpty());
  }

  @Test
  @DisplayName("a section that is not an object is dropped as unknown")
  void sectionNotObject() {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    reader.read(json("{\"general\": 5}"));
    assertEquals(List.of("Dropped unknown key 'general'"), reader.warnings());
  }

  @Test
  @DisplayName("unknown keys inside a nested path are dropped with their full path")
  void nestedUnknown() {
    final DeclaredSetting<Integer> deep = DeclaredSetting.integer("delayTicks", 10, 1, 99);
    final DeclaredSpec spec =
        DeclaredSpec.builder("nested")
            .add(DeclaredSection.world("gunpowder", deep).jsonKey("explosive.gunpowder"))
            .build();
    final ConfigReader reader = new ConfigReader(spec.worldSections());
    final SettingValues values =
        reader.read(
            json(
                "{\"explosive\": {\"gunpowder\": {\"delayTicks\": 7, \"power\": 2},"
                    + " \"tnt\": {}}, \"loose\": 1}"));
    assertEquals(7, values.get(deep));
    assertTrue(reader.changed());
    assertEquals(
        List.of(
            "Dropped unknown key 'explosive.gunpowder.power'",
            "Dropped unknown key 'explosive.tnt'",
            "Dropped unknown key 'loose'"),
        reader.warnings());
  }

  @Test
  @DisplayName("an id flag that cannot be read is dropped with a warning and the rest is kept")
  void unreadableFlag() {
    final ConfigReader reader = new ConfigReader(specs.spec.worldSections());
    final SettingValues values =
        reader.read(json("{\"general\": {\"blocks\": {\"chest\": true, \"barrel\": 3}}}"));
    assertEquals(Map.of(Identifier.ofVanilla("chest"), true), values.get(specs.blocks));
    assertTrue(reader.changed());
    assertEquals(
        List.of("Dropped unusable entries of 'general.blocks': barrel"), reader.warnings());
  }

  private ConfigReader pair() {
    return new ConfigReader(
        DeclaredSpec.builder("m").section("size", min, max).build().worldSections());
  }

  private static JsonObject size(final int min, final int max) {
    return json("{\"size\": {\"min\": " + min + ", \"max\": " + max + "}}");
  }

  @Test
  @DisplayName("a file that breaks a rule is repaired once, with a warning naming both values")
  void repairsABrokenRule() {
    min.rule(ordered, ORDER, lowerMin);
    max.rule(ordered, ORDER, lowerMin);
    final ConfigReader reader = pair();
    final SettingValues values = reader.read(size(8, 5));
    assertEquals(5, values.get(min));
    assertEquals(5, values.get(max));
    assertTrue(reader.changed());
    assertEquals(
        List.of(
            "'size.min' was 8, which does not fit the settings around it, so it was brought to 5"),
        reader.warnings());
  }

  @Test
  @DisplayName("a file that keeps its rules is never handed to a repair")
  void leavesAGoodFileAlone() {
    max.rule(ordered, ORDER, values -> values.with(min, 0));
    final ConfigReader reader = pair();
    assertEquals(4, reader.read(size(4, 5)).get(min));
    assertFalse(reader.changed());
    assertTrue(reader.warnings().isEmpty());
  }

  @Test
  @DisplayName("a broken rule with no repair loads the values as they are, without a warning")
  void noRepair() {
    max.rule(ordered, ORDER);
    final ConfigReader reader = pair();
    assertEquals(8, reader.read(size(8, 5)).get(min));
    assertFalse(reader.changed());
    assertTrue(reader.warnings().isEmpty());
  }

  @Test
  @DisplayName("two broken rules on one setting are each repaired")
  void repairsTwoRules() {
    final Predicate<ConfigValues> even = values -> values.get(max) % 2 == 0;
    max.rule(ordered, ORDER, lowerMin)
        .rule(even, "reason.even", values -> values.with(max, values.get(max) + 1));
    final ConfigReader reader = pair();
    final SettingValues values = reader.read(size(8, 5));
    assertEquals(5, values.get(min));
    assertEquals(6, values.get(max));
    assertEquals(2, reader.warnings().size());
  }

  static Stream<Arguments> unusableRepairs() {
    return Stream.of(
        Arguments.of("changes nothing", repairTo(8, 5)),
        Arguments.of("leaves the rule broken", repairTo(7, 5)),
        Arguments.of("goes out of range", repairTo(8, 11)),
        Arguments.of("breaks a rule that held", repairTo(0, 5)),
        Arguments.of(
            "throws",
            (Repair)
                test ->
                    values -> {
                      throw new IllegalStateException("broken repair");
                    }),
        Arguments.of("returns nothing", (Repair) test -> values -> null));
  }

  private interface Repair {
    UnaryOperator<ConfigValues> of(ConfigReaderTest test);
  }

  private static Repair repairTo(final int newMin, final int newMax) {
    return test -> values -> values.with(test.min, newMin).with(test.max, newMax);
  }

  @ParameterizedTest(name = "a repair that {0} is logged once and not used")
  @MethodSource("unusableRepairs")
  void refusesAnUnusableRepair(final String fault, final Repair repair) {
    min.rule(values -> values.get(min) > 0, "reason.positive")
        .rule(ordered, ORDER, repair.of(this));
    max.rule(ordered, ORDER, repair.of(this));
    final ConfigReader reader = pair();
    final SettingValues values = reader.read(size(8, 5));
    assertEquals(8, values.get(min));
    assertEquals(5, values.get(max));
    assertFalse(reader.changed());
    assertEquals(1, reader.warnings().size());
    assertTrue(reader.warnings().getFirst().contains("'size.min'"));
    assertTrue(reader.warnings().getFirst().contains("'size.max'"));
  }

  @Test
  @DisplayName("a rule that throws is logged and the values load as they are")
  void aRuleThatThrows() {
    max.rule(values -> 10 / values.get(max) > 0, ORDER, lowerMin);
    final ConfigReader reader = pair();
    assertEquals(0, reader.read(size(0, 0)).get(max));
    assertTrue(reader.warnings().getFirst().contains("'size.max'"));
  }

  @Test
  @DisplayName(
      "a repair is judged and logged by the value that is kept, after snapping to its step")
  void judgesTheSnappedValue() {
    final DeclaredSetting<Double> near = DeclaredSetting.decimal("near", 0.2, 0.0, 1.0, 0.1);
    final DeclaredSetting<Double> far = DeclaredSetting.decimal("far", 0.5, 0.0, 1.0, 0.1);
    far.rule(
        values -> values.get(far) >= values.get(near) + 0.1,
        "reason.gap",
        values -> values.with(far, values.get(near) + 0.1));
    final DeclaredSpec spec = DeclaredSpec.builder("m").section("reach", near, far).build();
    final ConfigReader reader = new ConfigReader(spec.worldSections());
    final SettingValues values = reader.read(json("{\"reach\": {\"near\": 0.2, \"far\": 0.1}}"));
    assertEquals(0.1, values.get(far));
    assertFalse(reader.changed());
    assertEquals(1, reader.warnings().size());
  }
}
