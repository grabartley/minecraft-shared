package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.HashSet;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.loading.object.BakedAnimations;

public final class ClipFiles implements ClipSource {

  public static final ClipFiles LOADED = new ClipFiles();

  static final String FIRST_PERSON = ".first_person";

  private static final float TICKS_PER_SECOND = 20.0F;

  private final Set<Clip> reported = new HashSet<>();

  private ClipFiles() {}

  public static OptionalDouble seconds(final Clip clip) {
    return find(clip).stream().mapToDouble(found -> found.ticks() / TICKS_PER_SECOND).findFirst();
  }

  public void reloaded() {
    reported.clear();
  }

  @Override
  public boolean has(final Clip clip) {
    final boolean found = find(clip).isPresent();
    if (!found && reported.add(clip)) {
      Animation.LOGGER.error("No player clip {} in {}", clip, clip.file());
    }
    return found;
  }

  @Override
  public float ticks(final Clip clip) {
    return find(clip).map(LoadedClip::ticks).orElse(0.0F);
  }

  @Override
  public boolean loops(final Clip clip) {
    return find(clip).map(LoadedClip::loops).orElse(false);
  }

  @Override
  public ClipPose pose(final ClipPlay play, final float ticks) {
    return find(play.clip())
        .map(found -> found.at(ticks, !play.has(ClipOption.KEEPS_HANDS_STILL)))
        .orElse(ClipPose.REST);
  }

  private static Optional<LoadedClip> find(final Clip clip) {
    final BakedAnimations file = GeckoLibCache.getBakedAnimations().get(clip.file());
    return file == null
        ? Optional.empty()
        : Optional.ofNullable(file.getAnimation(clip.name()))
            .map(
                body ->
                    new LoadedClip(
                        body, Optional.ofNullable(file.getAnimation(clip.name() + FIRST_PERSON))));
  }
}
