package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.PieceFate;
import com.grahambartley.shared.gore.client.api.WoundLook;

public final class SeveredPiece {

  private final PieceModel model;
  private final WoundLook look;
  private final PieceFate fate;
  private final float yaw;
  private PieceFlight flight;
  private PieceFlight last;
  private int age;

  SeveredPiece(
      final PieceModel model,
      final WoundLook look,
      final PieceFate fate,
      final float yaw,
      final PieceFlight flight) {
    this.model = model;
    this.look = look;
    this.fate = fate;
    this.yaw = yaw;
    this.flight = flight;
    this.last = flight;
  }

  void advance(final PieceFlight next) {
    last = flight;
    flight = next;
    age++;
  }

  PieceModel model() {
    return model;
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
