package com.grahambartley.shared.gore.limb;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Map;

public record LimbCosts(Map<LimbLoss, LimbCost> costs) {

  public static final LimbCosts DEFAULT =
      new LimbCosts(
          Map.of(
              LimbLoss.ONE_LEG, new LimbCost(-0.4F, -0.1F, 0.0F, 0.0F, 0.0F, false),
              LimbLoss.BOTH_LEGS, new LimbCost(-0.75F, -1.0F, 0.0F, -0.4F, 0.4F, false),
              LimbLoss.CRAWL_ONE_ARM, new LimbCost(-0.1F, 0.0F, 0.0F, 0.0F, 0.0F, true),
              LimbLoss.CRAWL_NO_ARMS, new LimbCost(-0.15F, 0.0F, 0.0F, 0.0F, 0.0F, true),
              LimbLoss.MAIN_ARM, new LimbCost(0.0F, 0.0F, -0.25F, 0.0F, 0.0F, true),
              LimbLoss.REPLACED_LEG, new LimbCost(-0.15F, 0.0F, 0.0F, 0.0F, 0.0F, true),
              LimbLoss.REPLACED_ARM, new LimbCost(0.0F, 0.0F, -0.15F, 0.0F, 0.0F, true)));

  public static final Codec<LimbCosts> CODEC =
      Codec.unboundedMap(LimbLoss.CODEC, LimbCost.CODEC).xmap(LimbCosts::new, LimbCosts::costs);

  public LimbCosts {
    costs = Map.copyOf(costs);
  }

  public LimbCost of(final LimbLoss loss) {
    return costs.getOrDefault(loss, LimbCost.NONE);
  }

  public LimbCost total(final Collection<LimbLoss> losses) {
    return losses.stream().map(this::of).reduce(LimbCost.NONE, LimbCost::plus);
  }
}
