package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunSettingsCommandTest {

  private static CommandDispatcher<ServerCommandSource> dispatcher() {
    final CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
    GunSettingsCommand.register(dispatcher);
    return dispatcher;
  }

  private static ServerCommandSource source(final int level) {
    return new ServerCommandSource(
        CommandOutput.DUMMY, Vec3d.ZERO, Vec2f.ZERO, null, level, "test", Text.empty(), null, null);
  }

  private static boolean runs(final String command, final int level) {
    final ParseResults<ServerCommandSource> parsed = dispatcher().parse(command, source(level));
    return !parsed.getReader().canRead()
        && parsed.getExceptions().isEmpty()
        && parsed.getContext().build(command).getCommand() != null;
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "guns settings list test:pistol",
        "guns settings get test:pistol damage",
        "guns settings set test:pistol damage 7.5",
        "guns settings reset test:pistol",
        "guns settings reset test:pistol damage"
      })
  @DisplayName("an operator can list, read, change and reset a gun's settings")
  void operatorCommands(final String command) {
    assertTrue(runs(command, GunSettingsCommand.PERMISSION));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"guns settings set test:pistol damage 7.5", "guns settings list test:pistol"})
  @DisplayName("a player below the operator level cannot use the settings command")
  void needsOperator(final String command) {
    assertFalse(runs(command, GunSettingsCommand.PERMISSION - 1));
  }

  @ParameterizedTest
  @ValueSource(strings = {"guns settings set test:pistol damage", "guns settings get test:pistol"})
  @DisplayName("a command missing its last argument does not run")
  void incomplete(final String command) {
    assertFalse(runs(command, GunSettingsCommand.PERMISSION));
  }

  @Test
  @DisplayName("a gun the server has not loaded reads as the stat's default")
  void unknownGunValue() {
    assertEquals(
        GunStat.DAMAGE.defaultValue(),
        GunSettingsCommand.value(Identifier.of("test", "missing"), GunStat.DAMAGE));
  }
}
