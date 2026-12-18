package com.grahambartley.shared.testmod.client;

import com.grahambartley.shared.testmod.TestMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

public final class TestModClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    ItemTooltipCallback.EVENT.register(
        (stack, context, type, lines) -> {
          if (Registries.ITEM.getId(stack.getItem()).equals(TestMod.MARKER_ID)) {
            lines.add(Text.literal(MarkerTooltip.line(stack.getCount())));
          }
        });
  }
}
