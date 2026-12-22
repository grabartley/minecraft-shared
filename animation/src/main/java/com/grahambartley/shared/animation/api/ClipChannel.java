package com.grahambartley.shared.animation.api;

import com.grahambartley.shared.animation.Animation;
import net.minecraft.util.Identifier;

public record ClipChannel(Identifier id, int priority) {

  public static final ClipChannel POSE = new ClipChannel(Animation.id("pose"), 0);
  public static final ClipChannel ACTION = new ClipChannel(Animation.id("action"), 100);
}
