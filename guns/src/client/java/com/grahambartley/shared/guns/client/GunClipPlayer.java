package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClientClips;
import com.grahambartley.shared.guns.clip.ClipOutput;
import com.grahambartley.shared.guns.clip.GunStances;
import com.grahambartley.shared.guns.data.GunClip;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

final class GunClipPlayer {

  private record ToSelf(ClientPlayerEntity player) implements ClipOutput {
    @Override
    public void start(final ClipPlay play) {
      ClientClips.start(player, play);
    }

    @Override
    public void stop(final ClipChannel channel) {
      ClientClips.stop(player, channel);
    }
  }

  private GunClipPlayer() {}

  static void tick(final MinecraftClient client) {
    if (client.player != null) {
      GunStances.follow(
          client.player, ClientAim.raising(), ScopeSway.steadying(), new ToSelf(client.player));
    }
  }

  static void check(final GunData data) {
    ClientClips.check(
        data.guns().values().stream()
            .flatMap(
                gun ->
                    Stream.concat(
                        gun.clips().authored().values().stream(),
                        gun.steps().stream().map(ReloadStep::clip).flatMap(Optional::stream)))
            .distinct()
            .toList());
  }

  static boolean sprints(final GunSpec gun) {
    return gun.clips()
        .find(GunClip.SPRINT)
        .filter(clip -> ClientClips.seconds(clip).isPresent())
        .isPresent();
  }
}
