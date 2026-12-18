package com.grahambartley.shared.gore.client.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {

  @Invoker("scale")
  void grahambartleyGore$scale(LivingEntity entity, MatrixStack matrices, float tickDelta);
}
