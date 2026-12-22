package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.LimbPass;
import com.grahambartley.shared.gore.client.api.WoundLook;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;

public final class RigPasses {

  private static Set<BodyPart> woundParts = null;
  private static LimbPass limbPass = null;

  private RigPasses() {}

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
        .flatMap(owner -> LimbBones.bone(pass, owner.getValue(), owner.getKey()))
        .ifPresent(limb -> LimbBones.drawAt(stack, bone, limb, buffer, light, overlay));
    return true;
  }

  public static Set<BodyPart> missing(final LivingEntity entity) {
    return entity == null ? Set.of() : Bodies.state(entity).missingParts();
  }

  public static Set<BodyPart> replaced(final LivingEntity entity) {
    return entity == null ? Set.of() : Bodies.state(entity).replacedParts();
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
