package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class GunBlocks {

  static final int FLASH_LIGHT = 15;

  public static final Block MUZZLE_FLASH =
      Registry.register(
          Registries.BLOCK,
          Guns.id("muzzle_flash"),
          new MuzzleFlashBlock(
              AbstractBlock.Settings.create()
                  .replaceable()
                  .noCollision()
                  .dropsNothing()
                  .luminance(state -> FLASH_LIGHT)
                  .pistonBehavior(PistonBehavior.DESTROY)));

  private GunBlocks() {}

  public static void register() {}
}
