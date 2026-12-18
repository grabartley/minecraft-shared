package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class RigBoneRule {

  private RigBoneRule() {}

  public static RigDraw body(
      final RigBody body,
      final Set<BodyPart> missing,
      final Set<BodyPart> replaced,
      final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return RigDraw.ALL;
    }
    final RigPart part = owner.get().getValue();
    final boolean lost = missing.contains(owner.get().getKey());
    if (bone.equals(part.bone()) || part.joints().contains(bone)) {
      if (lost) {
        return RigDraw.SKIP;
      }
      return replaced.contains(owner.get().getKey()) ? RigDraw.CHILDREN : RigDraw.ALL;
    }
    if (part.stump().filter(bone::equals).isPresent()) {
      return lost ? RigDraw.ALL : RigDraw.SKIP;
    }
    return RigDraw.SKIP;
  }

  public static RigDraw limb(final RigBody body, final Set<BodyPart> drawn, final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return RigDraw.CHILDREN;
    }
    if (!bone.equals(owner.get().getValue().bone())) {
      return RigDraw.SKIP;
    }
    return drawn.contains(owner.get().getKey()) ? RigDraw.ALL : RigDraw.CHILDREN;
  }

  public static RigDraw wound(final RigBody body, final Set<BodyPart> drawn, final String bone) {
    final Optional<Map.Entry<BodyPart, RigPart>> owner = body.owner(bone);
    if (owner.isEmpty()) {
      return RigDraw.CHILDREN;
    }
    final RigPart part = owner.get().getValue();
    final boolean shown = drawn.contains(owner.get().getKey());
    if (bone.equals(part.wound())) {
      return shown ? RigDraw.ALL : RigDraw.SKIP;
    }
    if (bone.equals(part.bone())) {
      return shown ? RigDraw.SKIP : RigDraw.CHILDREN;
    }
    return RigDraw.SKIP;
  }
}
