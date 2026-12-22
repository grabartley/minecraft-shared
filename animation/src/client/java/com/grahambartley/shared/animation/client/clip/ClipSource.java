package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;

public interface ClipSource {

  boolean has(Clip clip);

  float ticks(Clip clip);

  boolean loops(Clip clip);

  ClipPose pose(ClipPlay play, float ticks);
}
