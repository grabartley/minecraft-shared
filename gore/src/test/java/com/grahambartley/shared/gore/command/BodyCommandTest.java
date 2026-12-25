package com.grahambartley.shared.gore.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class BodyCommandTest {

  @ParameterizedTest(name = "{0} names {1}")
  @CsvSource({
    "right_arm, RIGHT_ARM",
    "left_arm, LEFT_ARM",
    "right_leg, RIGHT_LEG",
    "left_leg, LEFT_LEG"
  })
  @DisplayName("each limb can be named for a cut")
  void limb(final String name, final BodyPart part) {
    assertEquals(Optional.of(part), BodyCommand.limb(name));
  }

  @ParameterizedTest
  @ValueSource(strings = {"head", "tail", ""})
  @DisplayName("the head and names that are no part cannot be cut by command")
  void notALimb(final String name) {
    assertEquals(Optional.empty(), BodyCommand.limb(name));
  }

  @ParameterizedTest
  @ValueSource(strings = {"gore body cut @e", "gore body restore", "gore body sever @e right_arm"})
  @DisplayName("a body command missing its arguments, or with the old verb, does not run")
  void incomplete(final String command) {
    assertFalse(TestCommands.runs(command, GoreCommand.PERMISSION));
  }
}
