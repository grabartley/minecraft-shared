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
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;

public final class RigPasses {

  public enum Draw {
    SKIP(false, false),
    CHILDREN(false, true),
    ALL(true, true);

    private final boolean cubes;
    private final boolean descends;

    Draw(final boolean cubes, final boolean descends) {
      this.cubes = cubes;
      this.descends = descends;
    }

    public boolean cubes() {
      return cubes;
    }

    public boolean descends() {
      return descends;
    }
  }

  private static Set<BodyPart> woundParts = null;
  private static LimbPass limbPass = null;

  private RigPasses() {}

  public static Draw draw(final LivingEntity entity, final Identifier geo, final GeoBone bone) {
    final RigBody body = RigBodies.of(geo);
    if (woundParts != null) {
      return wound(body, woundParts, bone.getName());
    }
    if (limbPass != null) {
      return limb(body, limbPass.parts(), bone.getName());
    }
    return body(body, missing(entity), replaced(entity), bone.getName());
  }

  static Draw body(
      final RigBody body,
      final Set<BodyPart> missing,
      final Set<BodyPart> replaced,
      final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return Draw.ALL;
    }
    final RigPart part = owner.get().getValue();
    final boolean lost = missing.contains(owner.get().getKey());
    if (bone.equals(part.bone()) || part.joints().contains(bone)) {
      if (lost) {
        return Draw.SKIP;
      }
      return replaced.contains(owner.get().getKey()) ? Draw.CHILDREN : Draw.ALL;
    }
    if (part.stump().filter(bone::equals).isPresent()) {
      return lost ? Draw.ALL : Draw.SKIP;
    }
    return Draw.SKIP;
  }

  static Draw limb(final RigBody body, final Set<BodyPart> drawn, final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return Draw.CHILDREN;
    }
    if (!bone.equals(owner.get().getValue().bone())) {
      return Draw.SKIP;
    }
    return drawn.contains(owner.get().getKey()) ? Draw.ALL : Draw.CHILDREN;
  }

  static Draw wound(final RigBody body, final Set<BodyPart> drawn, final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return Draw.CHILDREN;
    }
    final RigPart part = owner.get().getValue();
    final boolean shown = drawn.contains(owner.get().getKey());
    if (bone.equals(part.wound())) {
      return shown ? Draw.ALL : Draw.SKIP;
    }
    if (bone.equals(part.bone())) {
      return shown ? Draw.SKIP : Draw.CHILDREN;
    }
    return Draw.SKIP;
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
