package com.grahambartley.shared.testserver.gore;

import static com.grahambartley.shared.testserver.gore.GoreKit.START;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.gore.bleed.Wounds;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import com.grahambartley.shared.gore.settings.GoreSetting;
import com.grahambartley.shared.gore.spray.Spray;
import com.grahambartley.shared.gore.spray.SprayPayload;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class GoreCutGameTest implements FabricGameTest {

  static final int BLEED_SECONDS = 7;
  static final float CUT_PITCH = 0.5F;
  static final float SOUTH = 90.0F;

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCutGameTest.aCutIsHeardByAPlayerNearby",
      tickLimit = START + 5)
  public void aCutIsHeardByAPlayerNearby(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final ServerPlayerEntity listener = TestPlayers.join(context, GoreKit.FIGHTER);
    context.runAtTick(
        START,
        () -> {
          ReceivedPackets.take(listener);
          GoreKit.cut(context, husk, "right_arm");
        });
    context.runAtTick(
        START + 1,
        () -> {
          final List<PlaySoundS2CPacket> sounds =
              ReceivedPackets.take(listener).stream()
                  .filter(PlaySoundS2CPacket.class::isInstance)
                  .map(PlaySoundS2CPacket.class::cast)
                  .filter(sound -> sound.getSound().value() == SoundEvents.ENTITY_SLIME_SQUISH)
                  .toList();
          context.assertEquals(sounds.size(), 1, "the cut sounds the player hears");
          context.assertEquals(sounds.getFirst().getPitch(), CUT_PITCH, "the cut's low pitch");
          context.assertTrue(Bodies.missing(husk, BodyPart.RIGHT_ARM), "the arm is gone");
          GoreKit.finish(context, listener);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCutGameTest.anOperatorCutsNamedLimbsAndGivesEveryPartBack",
      tickLimit = 10)
  public void anOperatorCutsNamedLimbsAndGivesEveryPartBack(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    final double walk = husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
    context.runAtTick(
        1,
        () -> {
          GoreKit.cut(context, husk, "left_leg");
          GoreKit.cut(context, husk, "right_arm");
          context.assertEquals(
              GoreKit.run(context, "gore body cut " + husk.getUuidAsString() + " head"),
              0,
              "the head is not a limb an operator can cut");
        });
    context.runAtTick(
        2,
        () -> {
          context.assertEquals(
              Bodies.state(husk).parts().keySet(),
              Set.of(BodyPart.LEFT_LEG, BodyPart.RIGHT_ARM),
              "the named limbs are cut");
          context.assertEquals(
              GoreKit.run(context, "gore body restore " + husk.getUuidAsString()),
              1,
              "the bodies restored");
        });
    context.runAtTick(
        3,
        () -> {
          context.assertTrue(GoreKit.whole(husk), "every part is back");
          context.assertEquals(
              husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              walk,
              "the walking speed is back");
          context.assertTrue(
              husk.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED)
                      .getModifier(LimbPenalties.SLOWER)
                  == null,
              "the leg cost is gone");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCutGameTest.aLostPartBleedsForTheBleedTime",
      tickLimit = 10)
  public void aLostPartBleedsForTheBleedTime(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN.with(GoreSetting.BLEED_SECONDS, BLEED_SECONDS));
    final HuskEntity husk = GoreKit.husk(context, 20.0F);
    context.runAtTick(1, () -> GoreKit.cut(context, husk, "right_arm"));
    context.runAtTick(
        2,
        () -> {
          context.assertEquals(
              Bodies.state(husk).parts().get(BodyPart.RIGHT_ARM).bleedTicks(),
              BLEED_SECONDS * 20,
              "the wound's bleed time");
          context.assertTrue(Wounds.bleeding(husk), "the wound is open");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCutGameTest.aBloodlessBodyDoesNotBleed",
      tickLimit = 10)
  public void aBloodlessBodyDoesNotBleed(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final IronGolemEntity golem = GoreKit.mob(context, EntityType.IRON_GOLEM, GoreKit.VICTIM);
    context.runAtTick(1, () -> GoreKit.cut(context, golem, "right_arm"));
    context.runAtTick(
        2,
        () -> {
          context.assertTrue(Bodies.missing(golem, BodyPart.RIGHT_ARM), "the arm is gone");
          context.assertEquals(
              Bodies.state(golem).parts().get(BodyPart.RIGHT_ARM).bleedTicks(),
              0,
              "a bloodless wound's bleed time");
          context.assertFalse(Wounds.bleeding(golem), "a bloodless body does not bleed");
          GoreKit.finish(context);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreCutGameTest.aCutBurstsBloodTheWayTheBlowWent",
      tickLimit = START + 5)
  public void aCutBurstsBloodTheWayTheBlowWent(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    context.getWorld().getServer().setPvpEnabled(true);
    final ServerPlayerEntity victim = TestPlayers.join(context, GoreKit.VICTIM);
    GoreKit.face(victim, GoreKit.NORTH);
    final ServerPlayerEntity fighter = GoreKit.fighter(context, Items.IRON_SWORD);
    context.runAtTick(
        START,
        () -> {
          GoreKit.hearsSprays(victim);
          victim.setHealth(10.0F);
          GoreKit.sprays(victim);
          GoreKit.aim(fighter, victim, 0.2, 0.5);
          fighter.attack(victim);
        });
    context.runAtTick(
        START + 1,
        () -> {
          final List<SprayPayload> severs =
              GoreKit.sprays(victim).stream().filter(SprayPayload::sever).toList();
          context.assertEquals(severs.size(), 1, "the sever bursts the victim sees");
          final SprayPayload burst = severs.getFirst();
          context.assertEquals(burst.entityId(), victim.getId(), "the burst's body");
          context.assertEquals(burst.spray(), Spray.SEVER, "a cut bursts blood");
          context.assertEquals(burst.sprayYaw(), SOUTH, "the burst goes the way the blow went");
          GoreKit.finish(context, fighter, victim);
        });
  }
}
