package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.hud.client.api.FillRing;
import com.grahambartley.shared.hud.client.api.FilmStrip;
import com.grahambartley.shared.hud.client.api.Ribbon;
import com.grahambartley.shared.hud.client.api.Stinger;
import com.grahambartley.shared.hud.client.api.Stingers;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class HudClientFixtures implements ClientModInitializer {

  private static final float TICKS = 40.0F;

  private static final FilmStrip LANTERN =
      FilmStrip.looping(Identifier.ofVanilla("textures/block/sea_lantern.png"), 16, 5);
  private static final FilmStrip FIRE =
      FilmStrip.looping(Identifier.ofVanilla("textures/block/fire_0.png"), 16, 32);

  private int held;
  private int clockHeld;

  @Override
  public void onInitializeClient() {
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> held = using(client, Items.STICK) ? held + 1 : 0);
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          clockHeld = using(client, Items.CLOCK) ? clockHeld + 1 : 0;
          if (clockHeld == 1) {
            Stingers.play(stinger());
          }
        });
    HudRenderCallback.EVENT.register(
        (context, counter) -> {
          if (held > 0) {
            FillRing.CROSSHAIR.drawRoundCrosshair(context, held / TICKS);
          }
        });
  }

  private static Stinger stinger() {
    return Stinger.lasting(4.0)
        .withTune(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE)
        .withLayer(LANTERN, 0.4, 2.1)
        .withLayer(FIRE, 2.1)
        .withRibbon(
            new Ribbon(
                Identifier.ofVanilla("widget/button"), Text.literal("All done"), 0xF3E0AE, 1.1))
        .withItems(List.of(new ItemStack(Items.DIAMOND), new ItemStack(Items.CAKE)), 2.0);
  }

  private static boolean using(final MinecraftClient client, final Item item) {
    return client.player != null
        && client.options.useKey.isPressed()
        && client.player.getMainHandStack().isOf(item);
  }
}
