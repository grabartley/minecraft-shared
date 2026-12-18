package com.grahambartley.shared.testmod.datagen;

import com.grahambartley.shared.testmod.TestMod;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.registry.RegistryWrapper;

public final class TestModDataGenerator implements DataGeneratorEntrypoint {

  @Override
  public void onInitializeDataGenerator(FabricDataGenerator generator) {
    generator.createPack().addProvider(EnglishNames::new);
  }

  private static final class EnglishNames extends FabricLanguageProvider {

    EnglishNames(
        FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registries) {
      super(output, registries);
    }

    @Override
    public void generateTranslations(
        RegistryWrapper.WrapperLookup registries, TranslationBuilder translations) {
      translations.add(TestMod.MARKER_ID.toTranslationKey("item"), "Marker");
    }
  }
}
