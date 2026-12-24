package com.grahambartley.shared.menus;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.recipe.FillGridPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class MenusMod implements ModInitializer {

  @Override
  public void onInitialize() {
    PayloadTypeRegistry.playC2S().register(FillGridPayload.ID, FillGridPayload.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        FillGridPayload.ID,
        (payload, context) ->
            RecipeStation.fill(context.player(), payload.recipe(), payload.asManyAsFit()));
  }
}
