package com.grahambartley.shared.testserver.menus;

import net.fabricmc.api.ModInitializer;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public final class MenusFixtures implements ModInitializer {

  public static final Identifier BENCH_ID = Identifier.of("gb_test_server", "bench");
  public static final Block BENCH =
      Registry.register(
          Registries.BLOCK,
          BENCH_ID,
          new BenchBlock(AbstractBlock.Settings.copy(Blocks.CRAFTING_TABLE)));
  public static final ScreenHandlerType<BenchScreenHandler> BENCH_SCREEN =
      Registry.register(
          Registries.SCREEN_HANDLER,
          BENCH_ID,
          new ScreenHandlerType<>(BenchScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

  @Override
  public void onInitialize() {
    Registry.register(Registries.ITEM, BENCH_ID, new BlockItem(BENCH, new Item.Settings()));
  }
}
