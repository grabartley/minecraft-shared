package com.grahambartley.shared.journal.client.api;

import vazkii.patchouli.api.IComponentRenderContext;

@FunctionalInterface
public interface LivePage {

  void draw(PageView page);

  default boolean click(
      final IComponentRenderContext book, final double x, final double y, final int button) {
    return false;
  }
}
