package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TestPlayerSpecTest {

  private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

  private final TestPlayerSpec base = TestPlayerSpec.at(new BlockPos(2, 1, 3));

  @Test
  @DisplayName("a block position stands the player on the middle of that block")
  void blockPosition() {
    assertEquals(new Vec3d(2.5, 1.0, 3.5), base.position());
  }

  @Test
  @DisplayName("an exact position is kept as given")
  void exactPosition() {
    assertEquals(
        new Vec3d(1.25, 2.0, 0.75), TestPlayerSpec.at(new Vec3d(1.25, 2.0, 0.75)).position());
  }

  @Test
  @DisplayName(
      "the defaults are a ticking survival player facing south, with join protection and no extras")
  void defaults() {
    assertEquals(0.0F, base.yaw());
    assertEquals(0.0F, base.pitch());
    assertEquals(Optional.empty(), base.name());
    assertEquals(Optional.empty(), base.id());
    assertEquals(GameMode.SURVIVAL, base.gameMode());
    assertFalse(base.isOperator());
    assertEquals(List.of(), base.channels());
    assertTrue(base.hasJoinProtection());
    assertTrue(base.runsPlayerTick());
    assertFalse(base.movesLikeItsClient());
  }

  @Test
  @DisplayName("each option returns a new spec and leaves the original alone")
  void immutable() {
    TestPlayerSpec changed =
        base.facing(90.0F, 30.0F)
            .named("Alex")
            .withId(ID)
            .creative()
            .operator()
            .declaring(Identifier.of("a", "b"))
            .withoutJoinProtection()
            .withoutPlayerTick();

    assertEquals(90.0F, changed.yaw());
    assertEquals(30.0F, changed.pitch());
    assertEquals(Optional.of("Alex"), changed.name());
    assertEquals(Optional.of(ID), changed.id());
    assertEquals(GameMode.CREATIVE, changed.gameMode());
    assertTrue(changed.isOperator());
    assertEquals(List.of(Identifier.of("a", "b")), changed.channels());
    assertFalse(changed.hasJoinProtection());
    assertFalse(changed.runsPlayerTick());
    assertEquals(changed.position(), base.position());

    assertEquals(GameMode.SURVIVAL, base.gameMode());
    assertFalse(base.isOperator());
    assertTrue(base.hasJoinProtection());
    assertTrue(base.runsPlayerTick());
  }

  @Test
  @DisplayName("a player moved by its client keeps that through later options")
  void movingLikeItsClient() {
    TestPlayerSpec moving = base.movingLikeItsClient().withoutJoinProtection();
    assertTrue(moving.movesLikeItsClient());
    assertTrue(moving.runsPlayerTick());
    assertFalse(base.movesLikeItsClient());
  }

  @Test
  @DisplayName("a player moved by its client can't go without its player tick, in either order")
  void movingNeedsThePlayerTick() {
    TestPlayerSpec still = base.withoutPlayerTick();
    TestPlayerSpec moving = base.movingLikeItsClient();
    assertThrows(IllegalArgumentException.class, still::movingLikeItsClient);
    assertThrows(IllegalArgumentException.class, moving::withoutPlayerTick);
  }

  @Test
  @DisplayName("facing a direction turns the player that way with a level pitch")
  void facingDirection() {
    TestPlayerSpec east = base.facing(10.0F, 45.0F).facing(Direction.EAST);
    assertEquals(270.0F, east.yaw());
    assertEquals(0.0F, east.pitch());
  }

  @Test
  @DisplayName("any game mode can be chosen")
  void gameMode() {
    assertEquals(GameMode.ADVENTURE, base.inGameMode(GameMode.ADVENTURE).gameMode());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "seventeen-letters"})
  @DisplayName("a name that is blank or longer than 16 characters is refused")
  void badNames(String name) {
    assertThrows(IllegalArgumentException.class, () -> base.named(name));
  }

  @Test
  @DisplayName("a 16 character name is allowed")
  void longestName() {
    assertEquals(Optional.of("sixteen-letters!"), base.named("sixteen-letters!").name());
  }

  @Test
  @DisplayName("declared channels are copied, so changing the array later has no effect")
  void channelsCopied() {
    Identifier[] channels = {Identifier.of("a", "b")};
    TestPlayerSpec spec = base.declaring(channels);
    channels[0] = Identifier.of("c", "d");
    assertEquals(List.of(Identifier.of("a", "b")), spec.channels());
  }
}
