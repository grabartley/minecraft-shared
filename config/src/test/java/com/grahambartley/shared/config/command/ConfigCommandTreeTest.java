package com.grahambartley.shared.config.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.TestSpecs.Mode;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigCommandTreeTest {

  private final TestSpecs specs = new TestSpecs();
  private final TestTarget target = new TestTarget(specs.spec);
  private final TestTarget.Source operator = TestTarget.Source.of(true);
  private final TestTarget.Source player = TestTarget.Source.of(false);

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("an operator sets every kind of value")
  void setsEveryKind() throws CommandSyntaxException {
    target.run(operator, "test_mod general enabled false");
    target.run(operator, "test_mod general delay 80");
    target.run(operator, "test_mod general chance 50.5");
    target.run(operator, "test_mod general mode everyone");
    target.run(operator, "test_mod general items torch, minecraft:stone");
    target.run(operator, "test_mod general blocks chest=true, minecraft:barrel=false");
    target.run(operator, "test_mod world radius 500");
    assertEquals(false, target.current().get(specs.enabled));
    assertEquals(80, target.current().get(specs.delay));
    assertEquals(50.5, target.current().get(specs.chance));
    assertEquals(Mode.EVERYONE, target.current().get(specs.mode));
    assertEquals(
        List.of(Identifier.ofVanilla("stone"), Identifier.ofVanilla("torch")),
        target.current().get(specs.items));
    assertEquals(
        Map.of(Identifier.ofVanilla("chest"), true, Identifier.ofVanilla("barrel"), false),
        target.current().get(specs.blocks));
    assertEquals(
        List.of("Set config.test_mod.world.radius to 500 blocks", "Takes effect after a restart"),
        operator.feedback().subList(operator.feedback().size() - 2, operator.feedback().size()));
    assertTrue(operator.errors().isEmpty());
  }

  @Test
  @DisplayName("an out of range value is refused with the range and nothing changes")
  void refusesOutOfRange() throws CommandSyntaxException {
    assertEquals(0, target.run(operator, "test_mod general delay 601"));
    assertEquals(
        List.of("config.test_mod.general.delay: Must be 1 to 600 ticks"), operator.errors());
    assertEquals(40, target.current().get(specs.delay));
  }

  @Test
  @DisplayName("an unknown option or unreadable list is refused with the reason")
  void refusesUnreadable() throws CommandSyntaxException {
    assertEquals(0, target.run(operator, "test_mod general mode nobody"));
    assertEquals(0, target.run(operator, "test_mod general items Bad Id"));
    assertEquals(0, target.run(operator, "test_mod general blocks chest"));
    assertEquals(
        List.of(
            "nobody is not an option. Options: owner_only, everyone",
            "Could not read Bad Id as a list of ids",
            "Could not use chest. Give each id once with true or false, such as minecraft:chest=true"),
        operator.errors());
  }

  @Test
  @DisplayName("an id with nothing after its colon is refused and nothing changes")
  void refusesNamelessIds() throws CommandSyntaxException {
    assertEquals(0, target.run(operator, "test_mod general items minecraft:"));
    assertEquals(0, target.run(operator, "test_mod general blocks minecraft:=true"));
    assertEquals(
        List.of(
            "config.test_mod.general.items: The id minecraft: has no name after the colon",
            "config.test_mod.general.blocks: The id minecraft: has no name after the colon"),
        operator.errors());
    assertEquals(specs.items.defaultValue(), target.current().get(specs.items));
    assertEquals(specs.blocks.defaultValue(), target.current().get(specs.blocks));
  }

  @Test
  @DisplayName("players can show and list settings but cannot set or reset them")
  void playersReadOnly() throws CommandSyntaxException {
    target.run(player, "test_mod general delay");
    assertEquals(
        List.of(
            "config.test_mod.general.delay (general delay): 40 ticks",
            "1 to 600 ticks, default 40"),
        player.feedback());
    assertThrows(
        CommandSyntaxException.class, () -> target.run(player, "test_mod general delay 5"));
    assertThrows(CommandSyntaxException.class, () -> target.run(player, "test_mod reset general"));
  }

  @Test
  @DisplayName("status lists every visible world setting and skips hidden ones")
  void status() throws CommandSyntaxException {
    assertEquals(9, target.run(player, "test_mod status"));
    assertEquals("config.test_mod.title settings", player.feedback().getFirst());
    assertTrue(player.feedback().stream().noneMatch(line -> line.contains("secret")));

    final TestTarget.Source elsewhere = TestTarget.Source.of(false);
    assertEquals(9, target.showStatus(elsewhere));
    assertEquals(player.feedback(), elsewhere.feedback());
  }

  @Test
  @DisplayName("help lists only the commands the caller can run")
  void help() throws CommandSyntaxException {
    assertEquals(2, target.run(player, "test_mod"));
    assertEquals(4, target.run(operator, "test_mod help"));
    assertTrue(
        operator.feedback().get(2).startsWith("/test_mod <section> <key> <new_value> "),
        operator.feedback().get(2));
  }

  @Test
  @DisplayName("reset puts a section or one setting back to its default")
  void reset() throws CommandSyntaxException {
    target.run(operator, "test_mod general delay 80");
    target.run(operator, "test_mod general enabled false");
    target.run(operator, "test_mod reset general delay");
    assertEquals(40, target.current().get(specs.delay));
    assertEquals(false, target.current().get(specs.enabled));
    target.run(operator, "test_mod reset general");
    assertEquals(true, target.current().get(specs.enabled));
  }

  @Test
  @DisplayName("hidden settings can still be set by command")
  void hiddenStillSet() throws CommandSyntaxException {
    target.run(operator, "test_mod general secret true");
    assertEquals(true, target.current().get(specs.secret));
  }

  @Test
  @DisplayName("aliases reach the same commands and show help on their own")
  void aliases() throws CommandSyntaxException {
    final DeclaredSetting<Integer> size = DeclaredSetting.integer("size", 1, 1, 9);
    final DeclaredSpec spec =
        DeclaredSpec.builder("dogs").section("pack", size).commandRoot("dogs", "du").build();
    final TestTarget aliased = new TestTarget(spec);
    aliased.run(operator, "du pack size 4");
    assertEquals(4, aliased.current().get(size));
    assertEquals(aliased.run(operator, "dogs"), aliased.run(operator, "du"));
  }

  static Stream<Arguments> typed() {
    return Stream.of(
        Arguments.of("general enabled ", List.of("false", "true")),
        Arguments.of("general delay ", List.of("1", "40", "600")),
        Arguments.of("general delay 4", List.of("40")),
        Arguments.of("general delay 40", List.of()),
        Arguments.of("general low ", List.of("0", "2", "10")),
        Arguments.of("general chance ", List.of("0", "90", "100")),
        Arguments.of("general chance 1", List.of("100")),
        Arguments.of("general mode ev", List.of("everyone")),
        Arguments.of("general items torch,minecraft:st", List.of("minecraft:stone")),
        Arguments.of("general blocks minecraft:st", List.of("minecraft:stone")),
        Arguments.of("general blocks torch=", List.of("false", "true")),
        Arguments.of("general blocks torch=true,minecraft:st", List.of("minecraft:stone")),
        Arguments.of("general blocks torch=true,stone=f", List.of("false")),
        Arguments.of("general blocks non", List.of("none")),
        Arguments.of("general blocks torch=true,non", List.of()),
        Arguments.of("general items torch,non", List.of()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("typed")
  @DisplayName("each kind suggests values that match what has been typed")
  void suggestions(final String typed, final List<String> expected) {
    assertEquals(expected, target.suggestions(operator, "test_mod " + typed));
  }

  @ParameterizedTest(name = "\"{0}\" suggests {1}")
  @CsvSource({"al, all", "non, ''", "'torch,al', ''"})
  @DisplayName("an allow list suggests all, only as the whole value, and never none")
  void allowListSuggestions(final String typed, final String expected) {
    final TestTarget allowing =
        new TestTarget(
            DeclaredSpec.builder("test_mod")
                .section(
                    "general",
                    DeclaredSetting.identifierAllowList("allowed", RegistryKeys.ITEM, List.of()))
                .build());
    assertEquals(
        expected.isEmpty() ? List.of() : List.of(expected),
        allowing.suggestions(operator, "test_mod general allowed " + typed));
  }

  static Stream<Arguments> numbers() {
    return Stream.of(
        Arguments.of("delay", plain(IntegerArgumentType.integer())),
        Arguments.of("chance", plain(DoubleArgumentType.doubleArg())));
  }

  private static <T> CommandNode<TestTarget.Source> plain(final ArgumentType<T> type) {
    return RequiredArgumentBuilder.<TestTarget.Source, T>argument("value", type).build();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("numbers")
  @DisplayName("a number is not merged with a plain value from one of the game's commands")
  void numbersStayApart(final String setting, final CommandNode<TestTarget.Source> plain) {
    final CommandNode<TestTarget.Source> number =
        target
            .dispatcher
            .findNode(List.of("test_mod", "general", setting))
            .getChildren()
            .iterator()
            .next();
    assertNotEquals(plain, number.createBuilder().executes(null).build());
  }

  private static TestSpecs verbSpecs() {
    return new TestSpecs(
        "test_mod", builder -> builder.commandGroup("config").commandLayout(CommandLayout.VERBS));
  }

  @Test
  @DisplayName("the verb layout sets, gets and resets a setting by its key alone")
  void verbLayout() throws CommandSyntaxException {
    final TestSpecs verbSpecs = verbSpecs();
    final TestTarget verbs = new TestTarget(verbSpecs.spec);
    verbs.run(operator, "test_mod config set delay 80");
    verbs.run(operator, "test_mod config set radius 500");
    assertEquals(80, verbs.current().get(verbSpecs.delay));
    verbs.run(player, "test_mod config get delay");
    assertEquals(
        List.of("config.test_mod.general.delay (delay): 80 ticks", "1 to 600 ticks, default 40"),
        player.feedback());
    verbs.run(operator, "test_mod config reset delay");
    assertEquals(40, verbs.current().get(verbSpecs.delay));
    assertEquals(500, verbs.current().get(verbSpecs.radius));
    verbs.run(operator, "test_mod config reset all");
    assertEquals(16, verbs.current().get(verbSpecs.radius));
  }

  @Test
  @DisplayName("the verb layout suggests the lowest, default and highest number")
  void verbNumbers() {
    final TestTarget verbs = new TestTarget(verbSpecs().spec);
    assertEquals(
        List.of("1", "16", "10000"), verbs.suggestions(operator, "test_mod config set radius "));
  }

  @ParameterizedTest
  @ValueSource(strings = {"test_mod config", "test_mod config list"})
  @DisplayName("the verb layout lists every visible setting")
  void verbList(final String command) throws CommandSyntaxException {
    assertEquals(9, new TestTarget(verbSpecs().spec).run(player, command));
  }

  private static Set<String> usable(final TestTarget target, final TestTarget.Source source) {
    return target.dispatcher.findNode(List.of("test_mod", "config")).getChildren().stream()
        .filter(node -> node.canUse(source))
        .map(CommandNode::getName)
        .collect(Collectors.toSet());
  }

  @Test
  @DisplayName("the verb layout hides set and reset from players who cannot run them")
  void verbsHidden() {
    final TestTarget verbs = new TestTarget(verbSpecs().spec);
    assertEquals(Set.of("get", "list"), usable(verbs, player));
    assertEquals(Set.of("get", "list", "set", "reset"), usable(verbs, operator));
    assertThrows(
        CommandSyntaxException.class, () -> verbs.run(player, "test_mod config set delay 80"));
    assertThrows(
        CommandSyntaxException.class, () -> verbs.run(player, "test_mod config reset all"));
  }

  @Test
  @DisplayName("a group moves the section commands under it and help names it")
  void groupedSections() throws CommandSyntaxException {
    final TestSpecs grouped = new TestSpecs("test_mod", builder -> builder.commandGroup("config"));
    final TestTarget groupTarget = new TestTarget(grouped.spec);
    groupTarget.run(operator, "test_mod config general delay 80");
    assertEquals(80, groupTarget.current().get(grouped.delay));
    groupTarget.run(player, "test_mod config");
    assertTrue(player.feedback().getFirst().startsWith("/test_mod config status "));
  }

  private static void registerOwnCommands(final CommandDispatcher<TestTarget.Source> dispatcher) {
    dispatcher.register(
        LiteralArgumentBuilder.<TestTarget.Source>literal("dogs")
            .executes(context -> 11)
            .then(
                LiteralArgumentBuilder.<TestTarget.Source>literal("sort").executes(context -> 12)));
  }

  @ParameterizedTest(name = "the mod registers first: {0}")
  @ValueSource(booleans = {true, false})
  @DisplayName("an alias reaches the mod's own commands whichever registered first")
  void aliasReachesOwnCommands(final boolean modFirst) throws CommandSyntaxException {
    final DeclaredSetting<Integer> size = DeclaredSetting.integer("size", 1, 1, 9);
    final DeclaredSpec spec =
        DeclaredSpec.builder("dogs")
            .section("pack", size)
            .commandRoot("dogs", "du")
            .commandGroup("config")
            .commandLayout(CommandLayout.VERBS)
            .build();
    final CommandDispatcher<TestTarget.Source> dispatcher = new CommandDispatcher<>();
    if (modFirst) {
      registerOwnCommands(dispatcher);
    }
    final TestTarget both = new TestTarget(spec, dispatcher);
    if (!modFirst) {
      registerOwnCommands(dispatcher);
    }
    assertEquals(11, both.run(player, "dogs"));
    assertEquals(11, both.run(player, "du"));
    assertEquals(12, both.run(player, "du sort"));
    both.run(operator, "du config set size 4");
    assertEquals(4, both.current().get(size));
  }

  @Test
  @DisplayName("an alias is closed to players the mod's own root is closed to")
  void aliasKeepsTheRootsRequirement() throws CommandSyntaxException {
    final CommandDispatcher<TestTarget.Source> dispatcher = new CommandDispatcher<>();
    dispatcher.register(
        LiteralArgumentBuilder.<TestTarget.Source>literal("dogs")
            .requires(TestTarget.Source::operator)
            .executes(context -> 11)
            .then(
                LiteralArgumentBuilder.<TestTarget.Source>literal("wipe").executes(context -> 12)));
    final TestTarget gated =
        new TestTarget(
            DeclaredSpec.builder("dogs")
                .section("pack", DeclaredSetting.integer("size", 1, 1, 9))
                .commandRoot("dogs", "du")
                .commandGroup("config")
                .build(),
            dispatcher);
    for (final String command : List.of("dogs", "du", "dogs wipe", "du wipe", "du config")) {
      assertThrows(CommandSyntaxException.class, () -> gated.run(player, command));
    }
    assertEquals(11, gated.run(operator, "du"));
    assertEquals(12, gated.run(operator, "du wipe"));
  }

  @Test
  @DisplayName("an alias on its own is an unknown command when the root does nothing on its own")
  void bareAliasOfAGroup() {
    final TestTarget aliased =
        new TestTarget(
            new TestSpecs(
                    "test_mod",
                    builder -> builder.commandRoot("test_mod", "tm").commandGroup("config"))
                .spec);
    assertThrows(CommandSyntaxException.class, () -> aliased.run(player, "test_mod"));
    assertThrows(CommandSyntaxException.class, () -> aliased.run(player, "tm"));
  }

  private static DeclaredSpec dotted(
      final DeclaredSetting<Integer> gold,
      final DeclaredSetting<Integer> iron,
      final CommandLayout layout) {
    return DeclaredSpec.builder("heist")
        .section("builtInLocks", gold, iron)
        .commandLayout(layout)
        .build();
  }

  static Stream<Arguments> dottedCommands() {
    return Stream.of(
        Arguments.of(
            CommandLayout.SECTIONS,
            "heist builtInLocks pick gold",
            "heist builtInLocks pick gold",
            "heist reset builtInLocks pick gold",
            "builtInLocks pick gold"),
        Arguments.of(
            CommandLayout.VERBS,
            "heist set pick gold",
            "heist get pick gold",
            "heist reset pick gold",
            "pick gold"));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("dottedCommands")
  @DisplayName("each part of a dotted key is a word of its own to set, show and reset")
  void dottedKeys(
      final CommandLayout layout,
      final String set,
      final String show,
      final String reset,
      final String name)
      throws CommandSyntaxException {
    final DeclaredSetting<Integer> gold = DeclaredSetting.integer("pick.gold", 40, 1, 600);
    final DeclaredSetting<Integer> iron =
        DeclaredSetting.integer("pick.iron", 100, 1, Integer.MAX_VALUE);
    final TestTarget locks = new TestTarget(dotted(gold, iron, layout));
    locks.run(operator, set + " 80");
    locks.run(operator, set.replace("gold", "iron") + " 5000");
    assertEquals(80, locks.current().get(gold));
    assertEquals(5000, locks.current().get(iron));
    locks.run(player, show);
    assertEquals(
        List.of("config.heist.builtInLocks.pick.gold (" + name + "): 80", "1 to 600, default 40"),
        player.feedback());
    assertEquals(List.of("gold", "iron"), locks.suggestions(operator, set.replace("gold", "")));
    assertEquals(
        List.of("1", "100"), locks.suggestions(operator, set.replace("gold", "iron") + " "));
    locks.run(operator, reset);
    assertEquals(40, locks.current().get(gold));
    assertEquals(5000, locks.current().get(iron));
  }

  private static TestSpecs keySpecs() {
    return new TestSpecs(
        "test_mod", builder -> builder.commandGroup("config").commandLayout(CommandLayout.KEYS));
  }

  @Test
  @DisplayName("the keys layout shows, sets and resets a setting straight after the group")
  void keysLayout() throws CommandSyntaxException {
    final TestSpecs keySpecs = keySpecs();
    final TestTarget keys = new TestTarget(keySpecs.spec);
    keys.run(operator, "test_mod config delay 80");
    keys.run(operator, "test_mod config radius 500");
    assertEquals(80, keys.current().get(keySpecs.delay));
    keys.run(player, "test_mod config delay");
    assertEquals(
        List.of("config.test_mod.general.delay (delay): 80 ticks", "1 to 600 ticks, default 40"),
        player.feedback());
    keys.run(operator, "test_mod config reset delay");
    assertEquals(40, keys.current().get(keySpecs.delay));
    assertEquals(500, keys.current().get(keySpecs.radius));
    keys.run(operator, "test_mod config delay 80");
    keys.run(operator, "test_mod config reset");
    assertEquals(40, keys.current().get(keySpecs.delay));
    assertEquals(16, keys.current().get(keySpecs.radius));
    assertEquals(9, keys.run(player, "test_mod config status"));
  }

  @Test
  @DisplayName("players can show settings in the keys layout but cannot set or reset them")
  void keysReadOnly() {
    final TestTarget keys = new TestTarget(keySpecs().spec);
    assertThrows(CommandSyntaxException.class, () -> keys.run(player, "test_mod config delay 80"));
    assertThrows(CommandSyntaxException.class, () -> keys.run(player, "test_mod config reset"));
    assertThrows(
        CommandSyntaxException.class, () -> keys.run(player, "test_mod config reset delay"));
  }

  @Test
  @DisplayName("help in the keys layout names no section")
  void keysHelp() throws CommandSyntaxException {
    final TestTarget keys = new TestTarget(keySpecs().spec);
    assertEquals(2, keys.run(player, "test_mod config"));
    assertEquals(4, keys.run(operator, "test_mod config help"));
    assertTrue(operator.feedback().get(1).startsWith("/test_mod config <key> "));
    assertTrue(operator.feedback().get(2).startsWith("/test_mod config <key> <new_value> "));
    assertTrue(operator.feedback().get(3).startsWith("/test_mod config reset [key] "));
    assertTrue(operator.feedback().stream().noneMatch(line -> line.contains("section")));
  }

  @Test
  @DisplayName("a runtime choice takes any name, spaces included, and default to unset it")
  void runtimeChoice() throws CommandSyntaxException {
    final DeclaredSetting<String> microphone = DeclaredSetting.runtimeChoice("microphone");
    final TestTarget radio =
        new TestTarget(DeclaredSpec.builder("radio").section("voice", microphone).build());
    assertEquals(
        List.of("default", "Studio Microphone", "Webcam"),
        radio.suggestions(operator, "radio voice microphone "));
    assertEquals(
        List.of("Studio Microphone"),
        radio.suggestions(operator, "radio voice microphone studio m"));
    radio.run(operator, "radio voice microphone Studio Microphone");
    assertEquals("Studio Microphone", radio.current().get(microphone));
    radio.run(operator, "radio voice microphone default");
    assertEquals("", radio.current().get(microphone));
    assertEquals(0, radio.run(operator, "radio voice microphone " + "a".repeat(257)));
    assertEquals(
        List.of("config.radio.voice.microphone: Must be at most 256 characters long"),
        operator.errors());
    assertEquals("", radio.current().get(microphone));
  }
}
