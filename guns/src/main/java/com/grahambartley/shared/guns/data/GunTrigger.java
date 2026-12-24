package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.api.FireAction;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record GunTrigger(FireAction action, TriggerControls controls) {

  public static final GunTrigger DEFAULTS = new GunTrigger(FireAction.SEMI, TriggerControls.HOLD);

  public static final MapCodec<GunTrigger> CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      FireAction.CODEC
                          .optionalFieldOf("action", DEFAULTS.action())
                          .forGetter(GunTrigger::action),
                      TriggerControls.CODEC
                          .optionalFieldOf("trigger_controls", DEFAULTS.controls())
                          .forGetter(GunTrigger::controls))
                  .apply(instance, GunTrigger::new));
}
