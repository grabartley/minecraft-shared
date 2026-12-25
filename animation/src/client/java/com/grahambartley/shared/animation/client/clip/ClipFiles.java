package com.grahambartley.shared.animation.client.clip;

import static com.grahambartley.shared.animation.Animation.LOGGER;
import static com.grahambartley.shared.animation.Animation.id;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.SharedConstants;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.loading.object.BakedAnimations;

public final class ClipFiles implements ClipSource, SimpleSynchronousResourceReloadListener {

  public static final ClipFiles LOADED = new ClipFiles();

  static final String FIRST_PERSON = ".first_person";

  private static final Identifier LISTENER = id("clips");

  private final Set<Clip> reported = new HashSet<>();

  private ClipFiles() {}

  public static OptionalDouble seconds(final Clip clip) {
    return find(clip).stream()
        .mapToDouble(found -> found.ticks() / (float) SharedConstants.TICKS_PER_SECOND)
        .findFirst();
  }

  @Override
  public Identifier getFabricId() {
    return LISTENER;
  }

  @Override
  public void reload(final ResourceManager manager) {
    reported.clear();
  }

  @Override
  public boolean has(final Clip clip) {
    final boolean found = find(clip).isPresent();
    if (!found && reported.add(clip)) {
      LOGGER.error("No player clip {} in {}", clip, clip.file());
    }
    return found;
  }

  @Override
  public float ticks(final Clip clip) {
    return find(clip).map(Loaded::ticks).orElse(0.0F);
  }

  @Override
  public boolean loops(final Clip clip) {
    return find(clip).map(Loaded::loops).orElse(false);
  }

  @Override
  public ClipPose pose(final ClipPlay play, final float ticks) {
    return find(play.clip())
        .map(found -> found.at(ticks, !play.has(ClipOption.KEEPS_HANDS_STILL)))
        .orElse(ClipPose.REST);
  }

  private static Optional<Loaded> find(final Clip clip) {
    final BakedAnimations file = GeckoLibCache.getBakedAnimations().get(clip.file());
    return file == null
        ? Optional.empty()
        : Optional.ofNullable(file.getAnimation(clip.name()))
            .map(
                body ->
                    new Loaded(
                        body, Optional.ofNullable(file.getAnimation(clip.name() + FIRST_PERSON))));
  }

  record Loaded(Animation body, Optional<Animation> view) {

    float ticks() {
      return (float) body.length();
    }

    boolean loops() {
      return body.loopType() == Animation.LoopType.LOOP;
    }

    ClipPose at(final float ticks, final boolean sways) {
      return new ClipPose(
          bones(body, ticks),
          view.map(own -> bones(own, ticks))
              .orElseGet(() -> sways ? HandSway.of(body, ticks) : Map.of()));
    }

    private static Map<String, BonePose> bones(final Animation clip, final float ticks) {
      final Map<String, BonePose> bones = new HashMap<>();
      for (final BoneAnimation bone : clip.boneAnimations()) {
        bones.put(bone.boneName(), BoneTracks.at(bone, ticks));
      }
      return bones;
    }
  }
}
