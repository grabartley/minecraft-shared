package com.grahambartley.shared.gore.client.mixin;

import net.minecraft.client.render.entity.model.AnimalModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AnimalModel.class)
public interface AnimalModelAccessor {

  @Accessor("headScaled")
  boolean grahambartleyGore$headScaled();

  @Accessor("invertedChildHeadScale")
  float grahambartleyGore$invertedChildHeadScale();

  @Accessor("invertedChildBodyScale")
  float grahambartleyGore$invertedChildBodyScale();

  @Accessor("childBodyYOffset")
  float grahambartleyGore$childBodyYOffset();
}
