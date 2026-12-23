package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;

import com.mojang.serialization.Codec;

public record TestEffect(int size) implements PowerEffect {

  public static final PowerEffectType<TestEffect> TYPE =
      PowerEffectType.register(
          id("effect"),
          Codec.INT.optionalFieldOf("size", 1).xmap(TestEffect::new, TestEffect::size));

  public static final String JSON = "{type:'test:effect'}";

  public static Power power(final String fields) {
    TYPE.id();
    return com.grahambartley.shared.skills.TestData.parse(
        Power.CODEC, "{effects:[" + JSON + "]" + fields + "}");
  }

  @Override
  public PowerEffectType<?> type() {
    return TYPE;
  }

  @Override
  public PowerAim aim(final PowerUse use) {
    return PowerAim.ready(() -> {});
  }
}
