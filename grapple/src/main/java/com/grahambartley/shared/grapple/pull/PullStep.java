package com.grahambartley.shared.grapple.pull;

import com.grahambartley.shared.grapple.api.GrappleEnding;
import net.minecraft.util.math.Vec3d;

public sealed interface PullStep {

  record Onward(PullSession session, Vec3d velocity) implements PullStep {}

  record Over(GrappleEnding ending) implements PullStep {}
}
