package com.grahambartley.shared.gore.client.mixin;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.client.wound.LostPartBones;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Mixin(GeoArmorRenderer.class)
abstract class GeoArmorRendererMixin {

  @Shadow(remap = false)
  protected GeoBone head;

  @Shadow(remap = false)
  protected GeoBone rightArm;

  @Shadow(remap = false)
  protected GeoBone leftArm;

  @Shadow(remap = false)
  protected GeoBone rightLeg;

  @Shadow(remap = false)
  protected GeoBone leftLeg;

  @Shadow(remap = false)
  protected GeoBone rightBoot;

  @Shadow(remap = false)
  protected GeoBone leftBoot;

  @Shadow(remap = false)
  protected Entity currentEntity;

  @Unique private List<GeoBone> grahambartleyGore$hidden = new ArrayList<>();

  @Inject(method = "preRender", at = @At("TAIL"))
  private void grahambartleyGore$hideLostParts(
      final MatrixStack poseStack,
      final Item animatable,
      final BakedGeoModel model,
      @Nullable final VertexConsumerProvider bufferSource,
      @Nullable final VertexConsumer buffer,
      final boolean isReRender,
      final float partialTick,
      final int packedLight,
      final int packedOverlay,
      final int colour,
      final CallbackInfo ci) {
    if (currentEntity instanceof LivingEntity living) {
      LostPartBones.show(grahambartleyGore$hidden);
      grahambartleyGore$hidden =
          LostPartBones.hide(
              Bodies.state(living),
              head,
              rightArm,
              leftArm,
              rightLeg,
              leftLeg,
              rightBoot,
              leftBoot);
    }
  }

  @Inject(
      method =
          "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V",
      at = @At("TAIL"))
  private void grahambartleyGore$showLostParts(
      final MatrixStack poseStack,
      @Nullable final VertexConsumer buffer,
      final int packedLight,
      final int packedOverlay,
      final int colour,
      final CallbackInfo ci) {
    LostPartBones.show(grahambartleyGore$hidden);
  }
}
