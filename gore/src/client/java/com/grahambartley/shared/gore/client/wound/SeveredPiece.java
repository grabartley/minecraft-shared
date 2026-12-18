package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;

public final class SeveredPiece {

  private final RigSource source;
  private final BodyPart part;
  private final WoundLook look;
  private final PieceFate fate;
  private final float yaw;
  private final PieceShape shape;
  private PieceFlight flight;
  private PieceFlight last;
  private int age;

  SeveredPiece(
      final RigSource source,
      final BodyPart part,
      final WoundLook look,
      final PieceFate fate,
      final float yaw,
      final PieceShape shape,
      final PieceFlight flight) {
    this.source = source;
    this.part = part;
    this.look = look;
    this.fate = fate;
    this.yaw = yaw;
    this.shape = shape;
    this.flight = flight;
    this.last = flight;
  }

  void advance(final PieceFlight next) {
    last = flight;
    flight = next;
    age++;
  }

  RigSource source() {
    return source;
  }

  BodyPart part() {
    return part;
  }

  WoundLook look() {
    return look;
  }

  PieceFate fate() {
    return fate;
  }

  float yaw() {
    return yaw;
  }

  PieceShape shape() {
    return shape;
  }

  PieceFlight flight() {
    return flight;
  }

  PieceFlight last() {
    return last;
  }

  int age() {
    return age;
  }

  PieceLife life() {
    return PieceLife.at(age, fate);
  }
}
