package com.grahambartley.shared.skills.api;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.text.Text;

public final class PowerAim {

  private static final Runnable NOTHING = () -> {};

  private final Optional<PowerRefusal> refusal;
  private final Optional<Object> choice;
  private final Optional<Text> prompt;
  private final Runnable effect;

  private PowerAim(
      final Optional<PowerRefusal> refusal,
      final Optional<Object> choice,
      final Optional<Text> prompt,
      final Runnable effect) {
    this.refusal = refusal;
    this.choice = choice;
    this.prompt = prompt;
    this.effect = Objects.requireNonNull(effect, "effect");
  }

  public static PowerAim ready(final Runnable effect) {
    return new PowerAim(Optional.empty(), Optional.empty(), Optional.empty(), effect);
  }

  public static PowerAim refused(final PowerRefusal reason) {
    return new PowerAim(Optional.of(reason), Optional.empty(), Optional.empty(), NOTHING);
  }

  public static PowerAim choose(final Object choice, final Text prompt) {
    return new PowerAim(Optional.empty(), Optional.of(choice), Optional.of(prompt), NOTHING);
  }

  public static <T> PowerAim at(
      final Optional<T> target, final PowerRefusal otherwise, final Consumer<T> effect) {
    return target
        .map(found -> ready(() -> effect.accept(found)))
        .orElseGet(() -> refused(otherwise));
  }

  public boolean isReady() {
    return refusal.isEmpty() && choice.isEmpty();
  }

  public Optional<PowerRefusal> refusal() {
    return refusal;
  }

  public Optional<Object> choice() {
    return choice;
  }

  public Optional<Text> prompt() {
    return prompt;
  }

  public void run() {
    if (!isReady()) {
      throw new IllegalStateException("Only a ready power can run");
    }
    effect.run();
  }
}
