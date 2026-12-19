package com.grahambartley.shared.gametest.mixin;

import java.util.Map;
import net.minecraft.server.ServerConfigEntry;
import net.minecraft.server.ServerConfigList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerConfigList.class)
public interface ServerConfigListAccessor {

  @Accessor("map")
  Map<String, ServerConfigEntry<?>> getEntriesByKey();

  @Invoker("toString")
  String keyOf(Object entryKey);
}
