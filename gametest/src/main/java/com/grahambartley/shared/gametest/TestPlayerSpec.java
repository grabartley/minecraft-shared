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

  private Vec3d position;
  private float yaw;
  private float pitch;
  private Optional<String> name = Optional.empty();
  private Optional<UUID> id = Optional.empty();
  private GameMode gameMode = GameMode.SURVIVAL;
  private boolean operator;
  private List<Identifier> channels = List.of();
  private boolean joinProtection = true;
  private boolean playerTick = true;
  private boolean clientMovement;

  private TestPlayerSpec(Vec3d position) {
    this.position = position;
  }

  public static TestPlayerSpec at(BlockPos relative) {
    return at(Vec3d.ofBottomCenter(relative));
  }

  public static TestPlayerSpec at(Vec3d relative) {
    return new TestPlayerSpec(Objects.requireNonNull(relative, "position"));
  }

  public TestPlayerSpec facing(float newYaw, float newPitch) {
    TestPlayerSpec copy = copy();
    copy.yaw = newYaw;
    copy.pitch = newPitch;
    return copy;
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
    TestPlayerSpec copy = copy();
    copy.name = Optional.of(newName);
    return copy;
  }

  public TestPlayerSpec withId(UUID newId) {
    TestPlayerSpec copy = copy();
    copy.id = Optional.of(Objects.requireNonNull(newId, "id"));
    return copy;
  }

  public TestPlayerSpec inGameMode(GameMode newGameMode) {
    TestPlayerSpec copy = copy();
    copy.gameMode = Objects.requireNonNull(newGameMode, "gameMode");
    return copy;
  }

  public TestPlayerSpec creative() {
    return inGameMode(GameMode.CREATIVE);
  }

  public TestPlayerSpec operator() {
    TestPlayerSpec copy = copy();
    copy.operator = true;
    return copy;
  }

  public TestPlayerSpec declaring(Identifier... newChannels) {
    TestPlayerSpec copy = copy();
    copy.channels = List.of(newChannels);
    return copy;
  }

  public TestPlayerSpec withoutJoinProtection() {
    TestPlayerSpec copy = copy();
    copy.joinProtection = false;
    return copy;
  }

  public TestPlayerSpec withoutPlayerTick() {
    TestPlayerSpec copy = copy();
    copy.playerTick = false;
    return copy.checked();
  }

  public TestPlayerSpec movingLikeItsClient() {
    TestPlayerSpec copy = copy();
    copy.clientMovement = true;
    return copy.checked();
  }

  private TestPlayerSpec checked() {
    if (clientMovement && !playerTick) {
      throw new IllegalArgumentException(
          "A player that moves like its client needs its player tick, so it can't go without it");
    }
    return this;
  }

  private TestPlayerSpec copy() {
    TestPlayerSpec copy = new TestPlayerSpec(position);
    copy.yaw = yaw;
    copy.pitch = pitch;
    copy.name = name;
    copy.id = id;
    copy.gameMode = gameMode;
    copy.operator = operator;
    copy.channels = channels;
    copy.joinProtection = joinProtection;
    copy.playerTick = playerTick;
    copy.clientMovement = clientMovement;
    return copy;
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

  boolean runsPlayerTick() {
    return playerTick;
  }

  boolean movesLikeItsClient() {
    return clientMovement;
  }
}
