package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.client.wound.RigPasses;
import java.util.List;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;

public final class WoundedRigs {

  private WoundedRigs() {}

  public static boolean drawsCubes(
      final LivingEntity entity, final Identifier geo, final GeoBone bone) {
    return RigPasses.draw(entity, geo, bone).cubes();
  }

  public static boolean drawsChildren(
      final LivingEntity entity, final Identifier geo, final GeoBone bone) {
    return RigPasses.draw(entity, geo, bone).descends();
  }

  public static boolean drawsLimb(
      final Identifier geo,
      final GeoBone bone,
      final MatrixStack stack,
      final VertexConsumer buffer,
      final int light,
      final int overlay) {
    return RigPasses.drawsLimb(geo, bone, stack, buffer, light, overlay);
  }

  public static List<LimbPass> limbs(final LivingEntity entity) {
    return entity == null ? List.of() : GoreClientEvents.LIMBS.invoker().limbs(entity);
  }
}
