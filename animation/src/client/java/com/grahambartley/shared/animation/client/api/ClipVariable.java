package com.grahambartley.shared.animation.client.api;

import net.minecraft.client.network.AbstractClientPlayerEntity;

@FunctionalInterface
public interface ClipVariable {

  double of(AbstractClientPlayerEntity player, float tickDelta);
}
