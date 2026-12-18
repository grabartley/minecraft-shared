package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.client.body.VillagerArms;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerResemblingModel.class)
abstract class VillagerResemblingModelMixin {

  @Shadow @Final private ModelPart root;

  @ModifyReturnValue(method = "getModelData", at = @At("RETURN"))
  private static ModelData grahambartleyGore$addArmsApart(final ModelData data) {
    VillagerArms.addTo(data.getRoot());
    return data;
  }

  @Inject(method = "<init>", at = @At("TAIL"))
  private void grahambartleyGore$keepArmsApartHidden(final ModelPart part, final CallbackInfo ci) {
    VillagerArms.rest(root);
  }

  @Inject(method = "setAngles", at = @At("TAIL"))
  private void grahambartleyGore$swingArmsApart(
      final Entity entity,
      final float limbAngle,
      final float limbDistance,
      final float animationProgress,
      final float headYaw,
      final float headPitch,
      final CallbackInfo ci) {
    VillagerArms.pose(root, limbAngle, limbDistance);
  }
}
