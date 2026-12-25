package com.grahambartley.shared.gore.client.option;

import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Optional;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

public final class GoreLevelCommand {

  static final String NAME = "gorelevel";
  static final String CURRENT = "commands.gb_gore.gorelevel.current";
  static final String SET = "commands.gb_gore.gorelevel.set";

  private GoreLevelCommand() {}

  public static void register(final CommandDispatcher<FabricClientCommandSource> dispatcher) {
    final LiteralArgumentBuilder<FabricClientCommandSource> root =
        ClientCommandManager.literal(NAME)
            .executes(
                context -> {
                  context
                      .getSource()
                      .sendFeedback(
                          Text.translatable(
                              CURRENT, Text.translatable(GoreOptions.level().translationKey())));
                  return 1;
                });
    for (final GoreLevel level : GoreLevel.values()) {
      root.then(
          ClientCommandManager.literal(level.id())
              .executes(
                  context -> {
                    final Optional<Text> refusal = GoreLevelStore.set(level);
                    refusal.ifPresentOrElse(
                        context.getSource()::sendError,
                        () ->
                            context
                                .getSource()
                                .sendFeedback(
                                    Text.translatable(
                                        SET, Text.translatable(level.translationKey()))));
                    return refusal.isPresent() ? 0 : 1;
                  }));
    }
    dispatcher.register(root);
  }
}
