package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.fire.BulletEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PersistentProjectileEntity.class)
abstract class PersistentProjectileEntityMixin {

  @WrapOperation(
      method = "tick",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/World;raycast(Lnet/minecraft/world/RaycastContext;)Lnet/minecraft/util/hit/BlockHitResult;"))
  private BlockHitResult gbGuns$passThrough(
      final World world, final RaycastContext context, final Operation<BlockHitResult> original) {
    if ((Object) this instanceof BulletEntity bullet) {
      return bullet.castThrough(context);
    }
    return original.call(world, context);
  }

  @WrapOperation(
      method = "tick",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/block/BlockState;getCollisionShape(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/shape/VoxelShape;"))
  private VoxelShape gbGuns$notStuckInPassedBlock(
      final BlockState state,
      final BlockView world,
      final BlockPos pos,
      final Operation<VoxelShape> original) {
    if ((Object) this instanceof BulletEntity bullet && bullet.passedThrough(pos)) {
      return VoxelShapes.empty();
    }
    return original.call(state, world, pos);
  }
}
