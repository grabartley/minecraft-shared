package com.grahambartley.shared.gore.api;

import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.limb.CrawlRequests;
import com.grahambartley.shared.gore.limb.CrawlRules;
import net.minecraft.entity.LivingEntity;

public final class Crawling {

  private Crawling() {}

  public static boolean crawls(final LivingEntity entity) {
    return CrawlRequests.asked(entity)
        || entity.hasAttached(BodyAttachment.TYPE)
            && CrawlRules.crawls(Bodies.state(entity), LimbPenalties.aloft(entity));
  }

  public static boolean diesLow(final LivingEntity entity) {
    return CrawlRules.diesLow(crawls(entity), entity.hasVehicle());
  }
}
