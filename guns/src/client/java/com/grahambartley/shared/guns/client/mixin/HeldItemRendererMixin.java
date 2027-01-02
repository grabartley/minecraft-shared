package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.DrawnModel;
import com.grahambartley.shared.guns.client.HeldGun;
import com.grahambartley.shared.guns.client.LaserMuzzles;
import com.grahambartley.shared.guns.client.MuzzleFlashes;
import com.grahambartley.shared.guns.client.MuzzleWisps;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {

  @WrapMethod(
      method =
          "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
  private void gbGuns$effectsAtBarrel(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices,
      final VertexConsumerProvider consumers,
      final int light,
      final Operation<Void> original) {
    DrawnModel.watch();
    original.call(holder, stack, mode, leftHanded, matrices, consumers, light);
    final HeldGun gun = new HeldGun(holder, stack, mode, leftHanded, matrices, DrawnModel.take());
    MuzzleFlashes.inHand(gun, consumers);
    MuzzleWisps.inHand(gun);
    LaserMuzzles.inHand(gun);
  }
}
