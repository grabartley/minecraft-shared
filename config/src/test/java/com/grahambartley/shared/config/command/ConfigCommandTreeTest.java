package com.grahambartley.shared.config.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.TestSpecs.Mode;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    target.run(operator, "test_mod world radius 500");
    assertEquals(false, target.current().get(specs.enabled));
    assertEquals(80, target.current().get(specs.delay));
    assertEquals(50.5, target.current().get(specs.chance));
    assertEquals(Mode.EVERYONE, target.current().get(specs.mode));
    assertEquals(
        List.of(Identifier.ofVanilla("stone"), Identifier.ofVanilla("torch")),
        target.current().get(specs.items));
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
    assertEquals(
        List.of(
            "nobody is not an option. Options: owner_only, everyone",
            "Could not read Bad Id as a list of ids"),
        operator.errors());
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
    assertEquals(8, target.run(player, "test_mod status"));
    assertEquals("config.test_mod.title settings", player.feedback().getFirst());
    assertTrue(player.feedback().stream().noneMatch(line -> line.contains("secret")));
  }

  @Test
  @DisplayName("help lists only the commands the caller can run")
  void help() throws CommandSyntaxException {
    assertEquals(2, target.run(player, "test_mod"));
    assertEquals(4, target.run(operator, "test_mod help"));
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

  @Test
  @DisplayName("option and id suggestions match what has been typed")
  void suggestions() {
    final List<String> modes =
        target
            .dispatcher
            .getCompletionSuggestions(target.dispatcher.parse("test_mod general mode ev", operator))
            .join()
            .getList()
            .stream()
            .map(suggestion -> suggestion.getText())
            .toList();
    assertEquals(List.of("everyone"), modes);
    final List<String> ids =
        target
            .dispatcher
            .getCompletionSuggestions(
                target.dispatcher.parse("test_mod general items torch,minecraft:st", operator))
            .join()
            .getList()
            .stream()
            .map(suggestion -> suggestion.getText())
            .toList();
    assertEquals(List.of("minecraft:stone"), ids);
  }
}
