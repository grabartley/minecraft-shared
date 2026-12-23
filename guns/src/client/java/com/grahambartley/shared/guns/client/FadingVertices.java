package com.grahambartley.shared.guns.client;

import net.minecraft.client.render.VertexConsumer;

record FadingVertices(VertexConsumer inner, float alpha) implements VertexConsumer {

  @Override
  public VertexConsumer vertex(final float x, final float y, final float z) {
    inner.vertex(x, y, z);
    return this;
  }

  @Override
  public VertexConsumer color(final int red, final int green, final int blue, final int opacity) {
    inner.color(red, green, blue, Math.round(opacity * alpha));
    return this;
  }

  @Override
  public VertexConsumer texture(final float u, final float v) {
    inner.texture(u, v);
    return this;
  }

  @Override
  public VertexConsumer overlay(final int u, final int v) {
    inner.overlay(u, v);
    return this;
  }

  @Override
  public VertexConsumer light(final int u, final int v) {
    inner.light(u, v);
    return this;
  }

  @Override
  public VertexConsumer normal(final float x, final float y, final float z) {
    inner.normal(x, y, z);
    return this;
  }
}
