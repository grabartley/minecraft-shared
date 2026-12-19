package com.grahambartley.shared.awareness.client.look;

public record Triangle(
    float tipX, float tipY, float leftX, float leftY, float rightX, float rightY) {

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

  private static float length(final float x1, final float y1, final float x2, final float y2) {
    return (float) Math.hypot(x2 - x1, y2 - y1);
  }
}
