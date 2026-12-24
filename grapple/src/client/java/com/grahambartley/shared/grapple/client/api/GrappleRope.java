package com.grahambartley.shared.grapple.client.api;

import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record GrappleRope(Identifier texture, Start start) {

  public static GrappleRope fromHand(final Identifier texture, final Hand hand) {
    return new GrappleRope(texture, new FromHand(hand));
  }

  public static GrappleRope fromItem(
      final Identifier texture, final Item item, final Vec3d modelPoint) {
    return new GrappleRope(texture, new FromItem(item, modelPoint));
  }

  public sealed interface Start {}

  public record FromHand(Hand hand) implements Start {}

  public record FromItem(Item item, Vec3d modelPoint) implements Start {}
}
