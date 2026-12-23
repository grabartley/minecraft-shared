package com.grahambartley.shared.skills.bar;

import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.effect.ActiveSkills;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class BarChanges {

  private BarChanges() {}

  public static void register() {
    PayloadTypeRegistry.playC2S().register(PlacePowerPayload.ID, PlacePowerPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        PlacePowerPayload.ID,
        (payload, context) ->
            SkillPool.find(payload.pool())
                .map(pool -> change(context.player(), pool, payload.slot(), payload.skill()))
                .orElseGet(() -> Optional.of(PowerRefusal.UNKNOWN_SLOT))
                .ifPresent(refusal -> context.player().sendMessage(refusal.text(), true)));
  }

  public static Optional<PowerRefusal> change(
      final ServerPlayerEntity player,
      final SkillPool pool,
      final int slot,
      final Optional<Identifier> skill) {
    if (slot < 0 || slot >= PowerBar.SLOTS) {
      return Optional.of(PowerRefusal.UNKNOWN_SLOT);
    }
    final SkillData data = SkillData.of(player.getWorld());
    final PoolProgress progress = SkillProgress.get(player, pool);
    if (skill.isPresent()
        && !(ActiveSkills.of(player).containsKey(skill.get())
            && PowerBars.isPower(data, pool, skill.get()))) {
      return Optional.of(PowerRefusal.NO_POWER);
    }
    final PowerBar bar = PowerBars.saved(data, pool, progress);
    SkillProgress.save(
        player,
        pool,
        progress.withBar(
            skill.map(power -> bar.placed(slot, power)).orElseGet(() -> bar.cleared(slot))));
    return Optional.empty();
  }
}
