package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;

public interface ClipOutput {

  void start(ClipPlay play);

  void stop(ClipChannel channel);
}
