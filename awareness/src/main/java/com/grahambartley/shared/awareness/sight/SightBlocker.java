package com.grahambartley.shared.awareness.sight;

import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

@FunctionalInterface
public interface SightBlocker {

  SightBlocker NONE = (world, from, to) -> false;

  boolean blocks(World world, Vec3d from, Vec3d to);
}
