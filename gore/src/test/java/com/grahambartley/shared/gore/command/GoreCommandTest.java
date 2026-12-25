package com.grahambartley.shared.gore.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GoreCommandTest {

  @ParameterizedTest
  @ValueSource(strings = {"gore body cut @e right_arm", "gore body restore @e", "gore settings"})
  @DisplayName("an operator reaches the body and settings commands")
  void operator(final String command) {
    assertTrue(TestCommands.runs(command, GoreCommand.PERMISSION));
  }

  @ParameterizedTest
  @ValueSource(strings = {"gore body cut @e right_arm", "gore body restore @e", "gore settings"})
  @DisplayName("a player below the operator level cannot use any gore command")
  void needsOperator(final String command) {
    assertFalse(TestCommands.runs(command, GoreCommand.PERMISSION - 1));
  }
}
