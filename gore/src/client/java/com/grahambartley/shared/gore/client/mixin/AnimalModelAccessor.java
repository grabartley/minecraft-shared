package com.grahambartley.shared.gore.client.mixin;

import net.minecraft.client.render.entity.model.AnimalModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AnimalModel.class)
public interface AnimalModelAccessor {

  @Accessor("headScaled")
  boolean gbGore$headScaled();

  @Accessor("invertedChildHeadScale")
  float gbGore$invertedChildHeadScale();

  @Accessor("invertedChildBodyScale")
  float gbGore$invertedChildBodyScale();

  @Accessor("childBodyYOffset")
  float gbGore$childBodyYOffset();
}
