package com.grahambartley.shared.awareness.client.look;

public record Triangle(
    float tipX, float tipY, float leftX, float leftY, float rightX, float rightY) {

  private static final float ON_EDGE = 1.0e-4F;

  public boolean contains(final float x, final float y) {
    final float first = side(tipX, tipY, leftX, leftY, x, y);
    final float second = side(leftX, leftY, rightX, rightY, x, y);
    final float third = side(rightX, rightY, tipX, tipY, x, y);
    final boolean below = first < -ON_EDGE || second < -ON_EDGE || third < -ON_EDGE;
    final boolean above = first > ON_EDGE || second > ON_EDGE || third > ON_EDGE;
    return !(below && above);
  }

  public Triangle inset(final float by) {
    final float a = length(leftX, leftY, rightX, rightY);
    final float b = length(tipX, tipY, rightX, rightY);
    final float c = length(tipX, tipY, leftX, leftY);
    final float perimeter = a + b + c;
    final float centreX = (a * tipX + b * leftX + c * rightX) / perimeter;
    final float centreY = (a * tipY + b * leftY + c * rightY) / perimeter;
    final float area =
        Math.abs((leftX - tipX) * (rightY - tipY) - (rightX - tipX) * (leftY - tipY)) / 2.0F;
    final float inradius = 2.0F * area / perimeter;
    final float keep = Math.max(0.0F, (inradius - by) / inradius);
    return new Triangle(
        centreX + (tipX - centreX) * keep,
        centreY + (tipY - centreY) * keep,
        centreX + (leftX - centreX) * keep,
        centreY + (leftY - centreY) * keep,
        centreX + (rightX - centreX) * keep,
        centreY + (rightY - centreY) * keep);
  }

  private static float side(
      final float fromX,
      final float fromY,
      final float toX,
      final float toY,
      final float x,
      final float y) {
    return (toX - fromX) * (y - fromY) - (toY - fromY) * (x - fromX);
  }

  private static float length(final float x1, final float y1, final float x2, final float y2) {
    return (float) Math.hypot(x2 - x1, y2 - y1);
  }
}
