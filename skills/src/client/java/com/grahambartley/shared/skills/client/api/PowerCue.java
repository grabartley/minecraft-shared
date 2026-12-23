package com.grahambartley.shared.skills.client.api;

import net.minecraft.util.Identifier;

@FunctionalInterface
public interface PowerCue {

  void start(Identifier skill, int ticks);

  default void end(final Identifier skill) {}
}
