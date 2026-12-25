package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class GunActions {

  private record Started(GunClip action, ClipPlay play) {}

  private static final int AUTHORED_LENGTH = 0;
  private static final int SETTLE = 3;

  private static final PerHolder<ServerPlayerEntity, Map<Hand, Started>> LAST = new PerHolder<>();

  private GunActions() {}

  public static boolean play(
      final LivingEntity holder, final Hand hand, final GunSpec spec, final GunClip action) {
    return play(holder, hand, spec, action, AUTHORED_LENGTH);
  }

  public static boolean play(
      final LivingEntity holder,
      final Hand hand,
      final GunSpec spec,
      final GunClip action,
      final int ticks) {
    return play(holder, hand, action, spec.clips().find(action), ticks);
  }

  public static boolean play(
      final LivingEntity holder,
      final Hand hand,
      final GunClip action,
      final Optional<Clip> clip,
      final int ticks) {
    if (!(holder instanceof ServerPlayerEntity player)) {
      return false;
    }
    ServerStances.follow(player);
    if (!interrupts(action, running(player, hand))) {
      return false;
    }
    if (clip.isEmpty()) {
      PlayerClips.stop(player, GunChannels.action(hand));
      return false;
    }
    final ClipPlay play =
        timed(
            action,
            ClipPlay.once(clip.get(), GunChannels.action(hand))
                .with(action == GunClip.CLEAN ? ClipHand.of(hand) : GunStances.grip(player, hand))
                .lasting(ticks));
    PlayerClips.start(player, play);
    LAST.update(player, Map.of(), last -> with(last, hand, new Started(action, play)));
    return true;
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
    for (final Hand hand : Hand.values()) {
      end(holder, hand, action);
    }
  }

  public static void end(final LivingEntity holder, final Hand hand, final GunClip action) {
    if (holder instanceof ServerPlayerEntity player
        && running(player, hand).filter(action::equals).isPresent()) {
      PlayerClips.stop(player, GunChannels.action(hand));
    }
  }

  private static Optional<GunClip> running(final ServerPlayerEntity player, final Hand hand) {
    return LAST.get(player)
        .map(started -> started.get(hand))
        .filter(
            last ->
                PlayerClips.playing(player, GunChannels.action(hand))
                    .filter(last.play()::equals)
                    .isPresent())
        .map(Started::action);
  }

  private static Map<Hand, Started> with(
      final Map<Hand, Started> last, final Hand hand, final Started started) {
    final Hand other = ResolvedGun.other(hand);
    return last.containsKey(other)
        ? Map.of(hand, started, other, last.get(other))
        : Map.of(hand, started);
  }

  static boolean interrupts(final GunClip next, final Optional<GunClip> running) {
    return !givesWay(next) || running.filter(GunActions::takesTime).isEmpty();
  }

  static ClipPlay timed(final GunClip action, final ClipPlay play) {
    return switch (action) {
      case HIP_FIRE, AIMED_FIRE, DRY_CLICK, JAM ->
          play.blending(ClipPlay.MIN_BLEND, SETTLE).followingLook();
      case BASH -> play.blending(ClipPlay.MIN_BLEND, SETTLE);
      default -> play;
    };
  }

  private static boolean givesWay(final GunClip action) {
    return switch (action) {
      case DRY_CLICK, INSPECT, BASH -> true;
      default -> false;
    };
  }

  private static boolean takesTime(final GunClip action) {
    return switch (action) {
      case PARTIAL_RELOAD, EMPTY_RELOAD, CLEAR, CLEAN -> true;
      default -> false;
    };
  }
}
