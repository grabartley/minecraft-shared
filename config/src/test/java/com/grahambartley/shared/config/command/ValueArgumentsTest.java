package com.grahambartley.shared.config.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.spec.RuntimeChoiceKind;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValueArgumentsTest {

  private final TestSpecs specs = new TestSpecs();
  private final TestTarget target = new TestTarget(specs.spec);

  @Test
  @DisplayName("each kind reads with an unbounded argument so the edit gives the range reason")
  void types() {
    assertInstanceOf(BoolArgumentType.class, ValueArguments.type(specs.enabled.kind()));
    final IntegerArgumentType integer =
        assertInstanceOf(IntegerArgumentType.class, ValueArguments.type(specs.delay.kind()));
    assertEquals(Integer.MIN_VALUE, integer.getMinimum());
    assertInstanceOf(DoubleArgumentType.class, ValueArguments.type(specs.chance.kind()));
    assertEquals(
        StringArgumentType.StringType.SINGLE_WORD,
        ((StringArgumentType) ValueArguments.type(specs.mode.kind())).getType());
    assertEquals(
        StringArgumentType.StringType.GREEDY_PHRASE,
        ((StringArgumentType) ValueArguments.type(specs.items.kind())).getType());
    assertEquals(
        StringArgumentType.StringType.GREEDY_PHRASE,
        ((StringArgumentType) ValueArguments.type(specs.blocks.kind())).getType());
    assertEquals(
        StringArgumentType.StringType.GREEDY_PHRASE,
        ((StringArgumentType) ValueArguments.type(new RuntimeChoiceKind())).getType());
  }

  @Test
  @DisplayName("every kind but a bool, which suggests by itself, offers suggestions")
  void suggestions() {
    assertTrue(ValueArguments.suggestions(target, specs.mode).isPresent());
    assertTrue(ValueArguments.suggestions(target, specs.items).isPresent());
    assertTrue(ValueArguments.suggestions(target, specs.blocks).isPresent());
    assertTrue(ValueArguments.suggestions(target, specs.delay).isPresent());
    assertTrue(ValueArguments.suggestions(target, specs.chance).isPresent());
    assertTrue(ValueArguments.suggestions(target, specs.enabled).isEmpty());
  }
}
