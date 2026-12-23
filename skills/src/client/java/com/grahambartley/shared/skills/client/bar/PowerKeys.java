package com.grahambartley.shared.skills.client.bar;

import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.skills.power.UsePowerPayload;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;

public final class PowerKeys {

  private static final PageTurner PAGES = new PageTurner();

  private PowerKeys() {}

  public static void register() {
    final KeyBinding page = SkillKeys.page();
    final List<KeyBinding> powers =
        IntStream.range(0, PowerBar.SLOTS).mapToObj(SkillKeys::power).toList();
    ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client, page, powers));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> client.execute(PAGES::reset));
  }

  static Optional<SkillPool> page(final List<SkillPool> pages) {
    return PAGES.current(pages);
  }

  private static void tick(
      final MinecraftClient client, final KeyBinding page, final List<KeyBinding> powers) {
    while (page.wasPressed()) {
      if (client.player != null) {
        PAGES.next(PlayerPowers.pages(client.player));
      }
    }
    for (int slot = 0; slot < powers.size(); slot++) {
      while (powers.get(slot).wasPressed()) {
        if (client.player != null) {
          use(client.player, slot);
        }
      }
    }
  }

  private static void use(final ClientPlayerEntity player, final int slot) {
    PAGES
        .current(PlayerPowers.pages(player))
        .filter(pool -> PlayerPowers.bar(player, pool).get(slot).isPresent())
        .ifPresent(
            pool -> {
              PAGES.used(pool);
              ClientPlayNetworking.send(
                  new UsePowerPayload(pool.id(), slot, heading(player.input)));
            });
  }

  private static PowerHeading heading(final Input input) {
    return PowerHeading.of(
        input.pressingForward, input.pressingBack, input.pressingLeft, input.pressingRight);
  }
}
