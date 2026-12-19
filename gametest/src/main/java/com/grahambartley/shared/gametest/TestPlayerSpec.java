package com.grahambartley.shared.gametest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class TestPlayerSpec {

  static final int MAX_NAME_LENGTH = 16;

  private final Vec3d position;
  private final float yaw;
  private final float pitch;
  private final Optional<String> name;
  private final Optional<UUID> id;
  private final GameMode gameMode;
  private final boolean operator;
  private final List<Identifier> channels;
  private final boolean joinProtection;

  private TestPlayerSpec(
      Vec3d position,
      float yaw,
      float pitch,
      Optional<String> name,
      Optional<UUID> id,
      GameMode gameMode,
      boolean operator,
      List<Identifier> channels,
      boolean joinProtection) {
    this.position = position;
    this.yaw = yaw;
    this.pitch = pitch;
    this.name = name;
    this.id = id;
    this.gameMode = gameMode;
    this.operator = operator;
    this.channels = channels;
    this.joinProtection = joinProtection;
  }

  public static TestPlayerSpec at(BlockPos relative) {
    return at(Vec3d.ofBottomCenter(relative));
  }

  public static TestPlayerSpec at(Vec3d relative) {
    return new TestPlayerSpec(
        Objects.requireNonNull(relative, "position"),
        0.0F,
        0.0F,
        Optional.empty(),
        Optional.empty(),
        GameMode.SURVIVAL,
        false,
        List.of(),
        true);
  }

  public TestPlayerSpec facing(float newYaw, float newPitch) {
    return new TestPlayerSpec(
        position, newYaw, newPitch, name, id, gameMode, operator, channels, joinProtection);
  }

  public TestPlayerSpec facing(Direction direction) {
    return facing(Facing.yawOf(direction), 0.0F);
  }

  public TestPlayerSpec named(String newName) {
    Objects.requireNonNull(newName, "name");
    if (newName.isBlank() || newName.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "A player name has 1 to " + MAX_NAME_LENGTH + " characters, not \"" + newName + "\"");
    }
    return new TestPlayerSpec(
        position,
        yaw,
        pitch,
        Optional.of(newName),
        id,
        gameMode,
        operator,
        channels,
        joinProtection);
  }

  public TestPlayerSpec withId(UUID newId) {
    return new TestPlayerSpec(
        position,
        yaw,
        pitch,
        name,
        Optional.of(Objects.requireNonNull(newId, "id")),
        gameMode,
        operator,
        channels,
        joinProtection);
  }

  public TestPlayerSpec inGameMode(GameMode newGameMode) {
    return new TestPlayerSpec(
        position,
        yaw,
        pitch,
        name,
        id,
        Objects.requireNonNull(newGameMode, "gameMode"),
        operator,
        channels,
        joinProtection);
  }

  public TestPlayerSpec creative() {
    return inGameMode(GameMode.CREATIVE);
  }

  public TestPlayerSpec operator() {
    return new TestPlayerSpec(
        position, yaw, pitch, name, id, gameMode, true, channels, joinProtection);
  }

  public TestPlayerSpec declaring(Identifier... newChannels) {
    return new TestPlayerSpec(
        position, yaw, pitch, name, id, gameMode, operator, List.of(newChannels), joinProtection);
  }

  public TestPlayerSpec withoutJoinProtection() {
    return new TestPlayerSpec(position, yaw, pitch, name, id, gameMode, operator, channels, false);
  }

  Vec3d position() {
    return position;
  }

  float yaw() {
    return yaw;
  }

  float pitch() {
    return pitch;
  }

  Optional<String> name() {
    return name;
  }

  Optional<UUID> id() {
    return id;
  }

  GameMode gameMode() {
    return gameMode;
  }

  boolean isOperator() {
    return operator;
  }

  List<Identifier> channels() {
    return channels;
  }

  boolean hasJoinProtection() {
    return joinProtection;
  }
}
