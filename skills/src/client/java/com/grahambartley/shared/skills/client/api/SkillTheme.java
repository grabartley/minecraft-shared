package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.SkillsModule;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public final class SkillTheme {

  public static final int SMALLEST_FRAME = PowerBarLook.ICON_SIZE;
  public static final int LARGEST_FRAME = 32;
  public static final SkillTheme DEFAULT = builder().build();

  private final Optional<SkillBackdrop> backdrop;
  private final Identifier panel;
  private final Identifier header;
  private final Optional<Identifier> tooltip;
  private final Identifier point;
  private final Identifier experienceBar;
  private final Identifier experienceFill;
  private final Identifier scrollerTrack;
  private final Identifier scroller;
  private final Identifier hoveredScroller;
  private final Identifier tab;
  private final Identifier hoveredTab;
  private final Identifier selectedTab;
  private final int frameSize;
  private final Identifier learnedFrame;
  private final Identifier availableFrame;
  private final Identifier lockedFrame;
  private final Identifier rankPip;
  private final Identifier emptyPip;
  private final Identifier slot;
  private final Identifier emptySlot;
  private final Identifier liftedSlot;
  private final Identifier targetSlot;
  private final SkillLineStyle lines;
  private final int titleColour;
  private final int textColour;
  private final int mutedColour;
  private final int learnedColour;
  private final int availableColour;
  private final int refusedColour;
  private final int ruleColour;
  private final int ruleEdgeColour;
  private final int shadeColour;
  private final int focusColour;
  private final Supplier<SoundInstance> learnSound;
  private final Supplier<SoundInstance> placeSound;

  private SkillTheme(final Builder builder) {
    this.backdrop = builder.backdrop;
    this.panel = builder.panel;
    this.header = builder.header;
    this.tooltip = builder.tooltip;
    this.point = builder.point;
    this.experienceBar = builder.experienceBar;
    this.experienceFill = builder.experienceFill;
    this.scrollerTrack = builder.scrollerTrack;
    this.scroller = builder.scroller;
    this.hoveredScroller = builder.hoveredScroller;
    this.tab = builder.tab;
    this.hoveredTab = builder.hoveredTab;
    this.selectedTab = builder.selectedTab;
    this.frameSize = builder.frameSize;
    this.learnedFrame = builder.learnedFrame;
    this.availableFrame = builder.availableFrame;
    this.lockedFrame = builder.lockedFrame;
    this.rankPip = builder.rankPip;
    this.emptyPip = builder.emptyPip;
    this.slot = builder.slot;
    this.emptySlot = builder.emptySlot;
    this.liftedSlot = builder.liftedSlot;
    this.targetSlot = builder.targetSlot;
    this.lines = builder.lines;
    this.titleColour = builder.titleColour;
    this.textColour = builder.textColour;
    this.mutedColour = builder.mutedColour;
    this.learnedColour = builder.learnedColour;
    this.availableColour = builder.availableColour;
    this.refusedColour = builder.refusedColour;
    this.ruleColour = builder.ruleColour;
    this.ruleEdgeColour = builder.ruleEdgeColour;
    this.shadeColour = builder.shadeColour;
    this.focusColour = builder.focusColour;
    this.learnSound = builder.learnSound;
    this.placeSound = builder.placeSound;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Optional<SkillBackdrop> backdrop() {
    return backdrop;
  }

  public Identifier panel() {
    return panel;
  }

  public Identifier header() {
    return header;
  }

  public Optional<Identifier> tooltip() {
    return tooltip;
  }

  public Identifier point() {
    return point;
  }

  public Identifier experienceBar() {
    return experienceBar;
  }

  public Identifier experienceFill() {
    return experienceFill;
  }

  public Identifier scrollerTrack() {
    return scrollerTrack;
  }

  public Identifier scroller() {
    return scroller;
  }

  public Identifier hoveredScroller() {
    return hoveredScroller;
  }

  public Identifier tab() {
    return tab;
  }

  public Identifier hoveredTab() {
    return hoveredTab;
  }

  public Identifier selectedTab() {
    return selectedTab;
  }

  public int frameSize() {
    return frameSize;
  }

  public Identifier learnedFrame() {
    return learnedFrame;
  }

  public Identifier availableFrame() {
    return availableFrame;
  }

  public Identifier lockedFrame() {
    return lockedFrame;
  }

  public Identifier rankPip() {
    return rankPip;
  }

  public Identifier emptyPip() {
    return emptyPip;
  }

  public Identifier slot() {
    return slot;
  }

  public Identifier emptySlot() {
    return emptySlot;
  }

  public Identifier liftedSlot() {
    return liftedSlot;
  }

  public Identifier targetSlot() {
    return targetSlot;
  }

  public SkillLineStyle lines() {
    return lines;
  }

  public int titleColour() {
    return titleColour;
  }

  public int textColour() {
    return textColour;
  }

  public int mutedColour() {
    return mutedColour;
  }

  public int learnedColour() {
    return learnedColour;
  }

  public int availableColour() {
    return availableColour;
  }

  public int refusedColour() {
    return refusedColour;
  }

  public int ruleColour() {
    return ruleColour;
  }

  public int ruleEdgeColour() {
    return ruleEdgeColour;
  }

  public int shadeColour() {
    return shadeColour;
  }

  public int focusColour() {
    return focusColour;
  }

  public SoundInstance learnSound() {
    return learnSound.get();
  }

  public SoundInstance placeSound() {
    return placeSound.get();
  }

  public static final class Builder {

    private Optional<SkillBackdrop> backdrop = Optional.empty();
    private Identifier panel = Identifier.ofVanilla("popup/background");
    private Identifier header = Identifier.ofVanilla("widget/slider");
    private Optional<Identifier> tooltip = Optional.empty();
    private Identifier point = Identifier.ofVanilla("textures/item/experience_bottle.png");
    private Identifier experienceBar = Identifier.ofVanilla("widget/slider");
    private Identifier experienceFill = Identifier.ofVanilla("boss_bar/green_progress");
    private Identifier scrollerTrack = Identifier.ofVanilla("widget/scroller_background");
    private Identifier scroller = Identifier.ofVanilla("widget/slider_handle");
    private Identifier hoveredScroller = Identifier.ofVanilla("widget/slider_handle_highlighted");
    private Identifier tab = Identifier.ofVanilla("widget/button_disabled");
    private Identifier hoveredTab = Identifier.ofVanilla("widget/slider_highlighted");
    private Identifier selectedTab = Identifier.ofVanilla("widget/button");
    private int frameSize = 26;
    private Identifier learnedFrame = Identifier.ofVanilla("advancements/goal_frame_obtained");
    private Identifier availableFrame =
        Identifier.ofVanilla("advancements/challenge_frame_unobtained");
    private Identifier lockedFrame = Identifier.ofVanilla("advancements/task_frame_unobtained");
    private Identifier rankPip = SkillsModule.id("skill_screen/pip");
    private Identifier emptyPip = SkillsModule.id("skill_screen/empty_pip");
    private Identifier slot = SkillsModule.id("power_bar/slot");
    private Identifier emptySlot = SkillsModule.id("power_bar/empty_slot");
    private Identifier liftedSlot = SkillsModule.id("skill_screen/lifted_slot");
    private Identifier targetSlot = SkillsModule.id("skill_screen/target_slot");
    private SkillLineStyle lines =
        SkillLineStyle.of(
                SkillStroke.solid(1, 0xFF9A9A9A).dashed(3, 3), SkillStroke.solid(1, 0xFFFFD75E))
            .withEdge(SkillStroke.solid(3, 0xFF000000))
            .reaching(3);
    private int titleColour = 0xFFD75E;
    private int textColour = 0xFFFFFF;
    private int mutedColour = 0xA8A8A8;
    private int learnedColour = 0xFFD75E;
    private int availableColour = 0x55FF55;
    private int refusedColour = 0xFF7070;
    private int ruleColour = 0xFF5A5A5A;
    private int ruleEdgeColour = 0xFF000000;
    private int shadeColour = 0xC0101010;
    private int focusColour = 0xFFFFFFFF;
    private Supplier<SoundInstance> learnSound =
        () -> PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F);
    private Supplier<SoundInstance> placeSound =
        () -> PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.2F);

    private Builder() {}

    public Builder backdrop(final SkillBackdrop drawn) {
      this.backdrop = Optional.of(drawn);
      return this;
    }

    public Builder panel(final Identifier sprite) {
      this.panel = Objects.requireNonNull(sprite, "sprite");
      return this;
    }

    public Builder header(final Identifier sprite) {
      this.header = Objects.requireNonNull(sprite, "sprite");
      return this;
    }

    public Builder tooltip(final Identifier sprite) {
      this.tooltip = Optional.of(sprite);
      return this;
    }

    public Builder point(final Identifier icon) {
      this.point = Objects.requireNonNull(icon, "icon");
      return this;
    }

    public Builder experience(final Identifier bar, final Identifier fill) {
      this.experienceBar = Objects.requireNonNull(bar, "bar");
      this.experienceFill = Objects.requireNonNull(fill, "fill");
      return this;
    }

    public Builder scroller(
        final Identifier track, final Identifier normal, final Identifier hovered) {
      this.scrollerTrack = Objects.requireNonNull(track, "track");
      this.scroller = Objects.requireNonNull(normal, "normal");
      this.hoveredScroller = Objects.requireNonNull(hovered, "hovered");
      return this;
    }

    public Builder tabs(
        final Identifier normal, final Identifier hovered, final Identifier selected) {
      this.tab = Objects.requireNonNull(normal, "normal");
      this.hoveredTab = Objects.requireNonNull(hovered, "hovered");
      this.selectedTab = Objects.requireNonNull(selected, "selected");
      return this;
    }

    public Builder frames(
        final int size,
        final Identifier learned,
        final Identifier available,
        final Identifier locked) {
      if (size < SMALLEST_FRAME || size > LARGEST_FRAME) {
        throw new IllegalArgumentException(
            "A frame must be " + SMALLEST_FRAME + " to " + LARGEST_FRAME + " pixels: " + size);
      }
      this.frameSize = size;
      this.learnedFrame = Objects.requireNonNull(learned, "learned");
      this.availableFrame = Objects.requireNonNull(available, "available");
      this.lockedFrame = Objects.requireNonNull(locked, "locked");
      return this;
    }

    public Builder pips(final Identifier filled, final Identifier empty) {
      this.rankPip = Objects.requireNonNull(filled, "filled");
      this.emptyPip = Objects.requireNonNull(empty, "empty");
      return this;
    }

    public Builder slots(
        final Identifier filled,
        final Identifier empty,
        final Identifier lifted,
        final Identifier target) {
      this.slot = Objects.requireNonNull(filled, "filled");
      this.emptySlot = Objects.requireNonNull(empty, "empty");
      this.liftedSlot = Objects.requireNonNull(lifted, "lifted");
      this.targetSlot = Objects.requireNonNull(target, "target");
      return this;
    }

    public Builder lines(final SkillLineStyle style) {
      this.lines = Objects.requireNonNull(style, "style");
      return this;
    }

    public Builder textColours(final int title, final int text, final int muted) {
      this.titleColour = title;
      this.textColour = text;
      this.mutedColour = muted;
      return this;
    }

    public Builder stateColours(final int learned, final int available, final int refused) {
      this.learnedColour = learned;
      this.availableColour = available;
      this.refusedColour = refused;
      return this;
    }

    public Builder rules(final int line, final int edge) {
      this.ruleColour = line;
      this.ruleEdgeColour = edge;
      return this;
    }

    public Builder shade(final int colour) {
      this.shadeColour = colour;
      return this;
    }

    public Builder focus(final int colour) {
      this.focusColour = colour;
      return this;
    }

    public Builder sounds(
        final Supplier<SoundInstance> learn, final Supplier<SoundInstance> place) {
      this.learnSound = Objects.requireNonNull(learn, "learn");
      this.placeSound = Objects.requireNonNull(place, "place");
      return this;
    }

    public SkillTheme build() {
      return new SkillTheme(this);
    }
  }
}
