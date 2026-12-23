package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Identifier;

public final class PowerBarLook {

  public static final int SLOT_SIZE = 22;
  public static final int ICON_SIZE = 16;
  public static final int PAGE_SIGN_HEIGHT = 9;
  public static final PowerBarLook DEFAULT = builder().build();

  private static final Map<Identifier, PowerBarLook> LOOKS = new ConcurrentHashMap<>();

  private final Identifier slot;
  private final Identifier emptySlot;
  private final Identifier cooldown;
  private final Identifier pageSign;
  private final PowerBarPlace place;
  private final PowerMarks marks;
  private final int keyColour;
  private final int secondsColour;

  private PowerBarLook(final Builder builder) {
    this.slot = builder.slot;
    this.emptySlot = builder.emptySlot;
    this.cooldown = builder.cooldown;
    this.pageSign = builder.pageSign;
    this.place = builder.place;
    this.marks = builder.marks;
    this.keyColour = builder.keyColour;
    this.secondsColour = builder.secondsColour;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static void register(final SkillPool pool, final PowerBarLook look) {
    if (LOOKS.putIfAbsent(pool.id(), Objects.requireNonNull(look, "look")) != null) {
      throw new IllegalStateException("The power bar of " + pool + " already has a look");
    }
  }

  public static PowerBarLook of(final SkillPool pool) {
    return LOOKS.getOrDefault(pool.id(), DEFAULT);
  }

  public Identifier slot() {
    return slot;
  }

  public Identifier emptySlot() {
    return emptySlot;
  }

  public Identifier cooldown() {
    return cooldown;
  }

  public Identifier pageSign() {
    return pageSign;
  }

  public PowerBarPlace place() {
    return place;
  }

  public PowerMarks marks() {
    return marks;
  }

  public int keyColour() {
    return keyColour;
  }

  public int secondsColour() {
    return secondsColour;
  }

  public static final class Builder {

    private Identifier slot = SkillsModule.id("power_bar/slot");
    private Identifier emptySlot = SkillsModule.id("power_bar/empty_slot");
    private Identifier cooldown = SkillsModule.id("power_bar/cooldown");
    private Identifier pageSign = SkillsModule.id("power_bar/page_sign");
    private PowerBarPlace place = PowerBarPlace.rightEdge();
    private PowerMarks marks = (player, skill) -> PowerMark.NONE;
    private int keyColour = 0xE0E0E0;
    private int secondsColour = 0xFFFFFF;

    private Builder() {}

    public Builder slots(final Identifier filled, final Identifier empty) {
      this.slot = Objects.requireNonNull(filled, "filled");
      this.emptySlot = Objects.requireNonNull(empty, "empty");
      return this;
    }

    public Builder cooldown(final Identifier sprite) {
      this.cooldown = Objects.requireNonNull(sprite, "sprite");
      return this;
    }

    public Builder pageSign(final Identifier sprite) {
      this.pageSign = Objects.requireNonNull(sprite, "sprite");
      return this;
    }

    public Builder place(final PowerBarPlace where) {
      this.place = Objects.requireNonNull(where, "where");
      return this;
    }

    public Builder marks(final PowerMarks shown) {
      this.marks = Objects.requireNonNull(shown, "shown");
      return this;
    }

    public Builder keyColour(final int colour) {
      this.keyColour = colour;
      return this;
    }

    public Builder secondsColour(final int colour) {
      this.secondsColour = colour;
      return this;
    }

    public PowerBarLook build() {
      return new PowerBarLook(this);
    }
  }
}
