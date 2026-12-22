package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.api.Clip;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

public final class ExpectedClips {

  private static final List<Supplier<? extends Collection<Clip>>> EXPECTED = new ArrayList<>();

  private ExpectedClips() {}

  public static void add(final Supplier<? extends Collection<Clip>> clips) {
    EXPECTED.add(clips);
  }

  public static void check() {
    EXPECTED.stream().flatMap(clips -> clips.get().stream()).forEach(ClipFiles.LOADED::has);
  }
}
