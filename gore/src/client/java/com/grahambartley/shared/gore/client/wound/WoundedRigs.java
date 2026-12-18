package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.option.GoreLevel;
import com.grahambartley.shared.gore.client.option.GoreOptions;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;

public final class WoundedRigs {

  private static Set<BodyPart> woundParts = null;
  private static LimbPass limbPass = null;

  private WoundedRigs() {}

  public static RigDraw draw(final LivingEntity entity, final Identifier geo, final GeoBone bone) {
    final RigBody body = RigBodies.of(geo);
    if (woundParts != null) {
      return RigBoneRule.wound(body, woundParts, bone.getName());
    }
    if (limbPass != null) {
      return RigBoneRule.limb(body, limbPass.parts(), bone.getName());
    }
    return RigBoneRule.body(body, missing(entity), replaced(entity), bone.getName());
  }

  public static boolean drawsLimb(
      final Identifier geo,
      final GeoBone bone,
      final MatrixStack stack,
      final VertexConsumer buffer,
      final int light,
      final int overlay) {
    final LimbPass pass = limbPass;
    if (pass == null) {
      return false;
    }
    RigBodies.of(geo)
        .owner(bone.getName())
        .flatMap(owner -> pass.bone(owner.getValue(), owner.getKey()))
        .ifPresent(limb -> LimbModel.drawAt(stack, bone, limb, buffer, light, overlay));
    return true;
  }

  public static boolean drawsCubes(
      final LivingEntity entity, final Identifier geo, final GeoBone bone) {
    return draw(entity, geo, bone).cubes();
  }

  public static Set<BodyPart> missing(final LivingEntity entity) {
    return entity == null ? Set.of() : Bodies.state(entity).missingParts();
  }

  public static Set<BodyPart> replaced(final LivingEntity entity) {
    return entity == null ? Set.of() : Bodies.state(entity).replacedParts();
  }

  public static List<LimbPass> limbs(final LivingEntity entity) {
    return entity == null ? List.of() : GoreClientEvents.LIMBS.invoker().limbs(entity);
  }

  public static Map<WoundLook, Set<BodyPart>> looks(final LivingEntity entity) {
    final BodyState body = entity == null ? BodyState.WHOLE : Bodies.state(entity);
    if (body.whole()) {
      return Map.of();
    }
    final GoreLevel gore = GoreOptions.level();
    return WoundLooks.byLook(
        body,
        entity.getWorld().getTime(),
        gore,
        (part, look) ->
            GoreClientEvents.WOUND_LOOK
                .invoker()
                .look(entity, part, body.parts().get(part), gore, look));
  }

  public static void inLimbPass(final LimbPass pass, final Runnable draw) {
    limbPass = pass;
    try {
      draw.run();
    } finally {
      limbPass = null;
    }
  }

  public static void inWoundPass(final Set<BodyPart> parts, final Runnable draw) {
    woundParts = parts;
    try {
      draw.run();
    } finally {
      woundParts = null;
    }
  }
}
