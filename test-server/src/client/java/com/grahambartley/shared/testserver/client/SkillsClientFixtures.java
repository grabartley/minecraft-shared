package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.shared.guns.client.api.GunConditions;
import com.grahambartley.shared.guns.client.api.GunHud;
import com.grahambartley.shared.skills.client.api.PowerBarLook;
import com.grahambartley.shared.skills.client.api.PowerBarPlace;
import com.grahambartley.shared.skills.client.api.PowerCue;
import com.grahambartley.shared.skills.client.api.PowerCues;
import com.grahambartley.shared.skills.client.api.PowerMark;
import com.grahambartley.shared.skills.client.api.SkillKeys;
import com.grahambartley.shared.testserver.skills.CovenSkills;
import com.grahambartley.shared.testserver.skills.CrewSkills;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

public final class SkillsClientFixtures implements ClientModInitializer {

  private static final int SHADE = 0x50201040;
  private static final int BLOOD = 0xE04040;
  private static final int TOO_HEALTHY = 0x806060;

  private boolean shrouded;

  @Override
  public void onInitializeClient() {
    Controls.alsoWhen(SkillKeys.power(0), Conditions.inWorld(), GunConditions.nothingToReload());
    SkillTabFixtures.register();
    PowerBarLook.register(
        CovenSkills.NIGHT,
        PowerBarLook.builder()
            .place(PowerBarPlace.besideHotbar().raisedBy(GunHud::counterHeightOnRight))
            .keyColour(0xC8B8A0)
            .marks(
                (player, skill) -> {
                  final int tint =
                      player.getHealth() < player.getMaxHealth() ? PowerMark.NO_TINT : TOO_HEALTHY;
                  return PowerMark.tinted(tint).withSlotTint(tint).withText("2", BLOOD);
                })
            .build());
    PowerCues.register(
        CrewSkills.SHROUD_CUE,
        new PowerCue() {
          @Override
          public void start(final Identifier skill, final int ticks) {
            shrouded = true;
          }

          @Override
          public void end(final Identifier skill) {
            shrouded = false;
          }
        });
    PowerCues.register(
        CrewSkills.THUD_CUE,
        (skill, ticks) -> {
          final MinecraftClient client = MinecraftClient.getInstance();
          client.player.setPitch(client.player.getPitch() + 6.0F);
        });
    HudRenderCallback.EVENT.register(
        (context, counter) -> {
          if (shrouded) {
            context.fill(
                0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), SHADE);
          }
        });
  }
}
