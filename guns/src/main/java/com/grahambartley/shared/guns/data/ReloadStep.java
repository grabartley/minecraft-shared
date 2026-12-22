package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.animation.api.Clip;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record ReloadStep(
    String name,
    StepAction action,
    boolean onlyWhenChamberEmpty,
    Optional<Identifier> sound,
    Optional<Identifier> fouledSound,
    Optional<Clip> clip) {

  public static final String CHARGE = "charge";

  public static final Codec<ReloadStep> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.STRING.fieldOf("name").forGetter(ReloadStep::name),
                      StepAction.CODEC
                          .optionalFieldOf("action", StepAction.NONE)
                          .forGetter(ReloadStep::action),
                      Codec.BOOL
                          .optionalFieldOf("only_when_chamber_empty", false)
                          .forGetter(ReloadStep::onlyWhenChamberEmpty),
                      Identifier.CODEC.optionalFieldOf("sound").forGetter(ReloadStep::sound),
                      Identifier.CODEC
                          .optionalFieldOf("fouled_sound")
                          .forGetter(ReloadStep::fouledSound),
                      Clip.CODEC.optionalFieldOf("clip").forGetter(ReloadStep::clip))
                  .apply(instance, ReloadStep::new));

  public static ReloadStep charge(final Optional<Identifier> sound) {
    return new ReloadStep(
        CHARGE, StepAction.NONE, false, sound, Optional.empty(), Optional.empty());
  }

  public Optional<Identifier> sound(final boolean fouled) {
    return fouled && fouledSound.isPresent() ? fouledSound : sound;
  }
}
