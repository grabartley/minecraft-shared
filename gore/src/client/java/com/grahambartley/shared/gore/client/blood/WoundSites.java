package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.bleed.WoundSite;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

final class WoundSites {

  record Site(Vec3d at, Vec3d out) {}

  private WoundSites() {}

  static List<Site> of(
      final ClientWorld world, final LivingEntity living, final BodyState body, final long now) {
    final List<Site> sites = new ArrayList<>();
    for (final BodyPart part : body.openWounds(now)) {
      sites.add(
          new Site(WoundBleeds.site(world, living, part), WoundSite.outward(part, living.bodyYaw)));
    }
    if (body.gashed(now)) {
      sites.add(
          new Site(
              living
                  .getPos()
                  .add(
                      WoundSite.gash(
                          living.getHeight(),
                          living.getPose() == EntityPose.STANDING
                              || living.getPose() == EntityPose.CROUCHING)),
              WoundSite.gashOutward(living.bodyYaw)));
    }
    return sites;
  }
}
