package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.grapple.api.GrappleLedge;
import com.grahambartley.shared.grapple.client.api.GrappleRope;
import com.grahambartley.shared.grapple.client.api.GrappleRopes;
import com.grahambartley.shared.hud.client.api.FillRing;
import com.grahambartley.shared.testserver.grapple.GrappleFixtures;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class GrappleClientFixtures implements ClientModInitializer {

  private static final Identifier ROPE =
      Identifier.ofVanilla("textures/block/stripped_oak_log.png");
  private static final Vec3d MIDDLE_OF_THE_ITEM = new Vec3d(8.0, 8.0, 8.0);

  @Override
  public void onInitializeClient() {
    GrappleRopes.register(
        GrappleFixtures.CLIMB,
        GrappleRope.fromItem(ROPE, GrappleFixtures.CLIMBS, MIDDLE_OF_THE_ITEM));
    GrappleRopes.register(GrappleFixtures.DRAG, GrappleRope.fromHand(ROPE, Hand.MAIN_HAND));
    HudRenderCallback.EVENT.register(
        (context, counter) -> {
          if (canClimb(MinecraftClient.getInstance())) {
            FillRing.CROSSHAIR.drawRoundCrosshair(context, 1.0F);
          }
        });
  }

  private static boolean canClimb(final MinecraftClient client) {
    return client.player != null
        && client.player.getMainHandStack().isOf(GrappleFixtures.CLIMBS)
        && GrappleLedge.lookedAt(client.player, GrappleFixtures.CLIMB_RANGE).isPresent();
  }
}
