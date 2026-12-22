package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class GunActions {

  private static final int AUTHORED_LENGTH = 0;

  private static final PerHolder<ServerPlayerEntity, Map<Hand, GunClip>> LAST = new PerHolder<>();

  private GunActions() {}

  public static void play(
      final LivingEntity holder, final Hand hand, final GunSpec spec, final GunClip action) {
    play(holder, hand, spec, action, AUTHORED_LENGTH);
  }

  public static void play(
      final LivingEntity holder,
      final Hand hand,
      final GunSpec spec,
      final GunClip action,
      final int ticks) {
    play(holder, hand, action, spec.clips().find(action), ticks);
  }

  public static void play(
      final LivingEntity holder,
      final Hand hand,
      final GunClip action,
      final Optional<Clip> clip,
      final int ticks) {
    if (!(holder instanceof ServerPlayerEntity player)) {
      return;
    }
    ServerStances.follow(player);
    if (clip.isEmpty()) {
      PlayerClips.stop(player, GunChannels.action(hand));
      return;
    }
    final ClipPlay play =
        ClipPlay.once(clip.get(), GunChannels.action(hand))
            .with(action == GunClip.CLEAN ? ClipHand.of(hand) : GunStances.grip(player, hand))
            .lasting(ticks);
    PlayerClips.start(player, followsLook(action) ? play.followingLook() : play);
    LAST.update(player, Map.of(), last -> with(last, hand, action));
  }

  public static void shot(final LivingEntity shooter, final Hand hand, final GunSpec spec) {
    final boolean aimed =
        hand == Hand.MAIN_HAND
            && shooter instanceof ServerPlayerEntity player
            && Aims.raising(player);
    play(shooter, hand, spec, aimed ? GunClip.AIMED_FIRE : GunClip.HIP_FIRE);
  }

  public static void dryClick(final LivingEntity holder, final Hand hand, final GunSpec spec) {
    GunNoise.play(holder, spec.sounds().click());
    play(holder, hand, spec, GunClip.DRY_CLICK);
  }

  public static void end(final LivingEntity holder, final GunClip action) {
    if (!(holder instanceof ServerPlayerEntity player)) {
      return;
    }
    LAST.get(player).orElse(Map.of()).entrySet().stream()
        .filter(last -> last.getValue() == action)
        .forEach(last -> PlayerClips.stop(player, GunChannels.action(last.getKey())));
  }

  static boolean followsLook(final GunClip action) {
    return switch (action) {
      case HIP_FIRE, AIMED_FIRE, DRY_CLICK, JAM -> true;
      default -> false;
    };
  }

  private static Map<Hand, GunClip> with(
      final Map<Hand, GunClip> last, final Hand hand, final GunClip action) {
    final Hand other = hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
    return last.containsKey(other)
        ? Map.of(hand, action, other, last.get(other))
        : Map.of(hand, action);
  }
}
