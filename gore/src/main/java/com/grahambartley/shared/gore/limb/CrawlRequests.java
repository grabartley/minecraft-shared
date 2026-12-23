package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.api.GoreEvents;
import net.minecraft.entity.LivingEntity;

public final class CrawlRequests {

  private CrawlRequests() {}

  public static boolean asked(final LivingEntity entity) {
    return GoreEvents.CRAWLS.invoker().test(entity);
  }
}
