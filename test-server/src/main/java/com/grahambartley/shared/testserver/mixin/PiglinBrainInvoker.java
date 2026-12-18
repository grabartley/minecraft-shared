package com.grahambartley.shared.testserver.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.PiglinBrain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PiglinBrain.class)
public interface PiglinBrainInvoker {

  @Invoker("isHoldingCrossbow")
  static boolean grahambartleyTestServer$isHoldingCrossbow(final LivingEntity piglin) {
    throw new AssertionError();
  }
}
