package com.grahambartley.shared.animation.client.api;

import java.util.Map;

public record ClipPose(Map<String, BonePose> body, Map<String, BonePose> view) {

  public static final ClipPose REST = new ClipPose(Map.of(), Map.of());

  public ClipPose {
    body = Map.copyOf(body);
    view = Map.copyOf(view);
  }

  public BonePose bodyBone(final String name) {
    return body.getOrDefault(name, BonePose.REST);
  }

  public BonePose viewBone(final String name) {
    return view.getOrDefault(name, BonePose.REST);
  }
}
