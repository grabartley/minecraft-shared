package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.Optional;
import java.util.Set;
import software.bernie.geckolib.cache.object.GeoBone;

public record LimbPass(LimbModel model, String suffix, Set<BodyPart> parts) {

  public LimbPass {
    parts = Set.copyOf(parts);
  }

  public static LimbPass of(final LimbModel model, final Set<BodyPart> parts) {
    return new LimbPass(model, "", parts);
  }

  public String boneName(final RigPart rig, final BodyPart part) {
    return rig.limbBone(part) + suffix;
  }

  public Optional<GeoBone> bone(final RigPart rig, final BodyPart part) {
    return model.bone(boneName(rig, part));
  }
}
