package com.grahambartley.shared.grapple.pull;

import net.minecraft.util.math.Vec3d;

public sealed interface PullRoute permits ShortRoute, LedgeRoute {

  double distanceFrom(Puller puller);

  int legsFrom(Puller puller);

  int idleTicksAllowed(Puller puller);

  boolean reaches(Puller puller, double speed);

  Vec3d velocity(Puller puller, double speed);

  int ticksAllowed(Puller puller, double topSpeed, double acceleration);
}
