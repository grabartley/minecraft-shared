package com.grahambartley.shared.datafiles.api;

import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;

public final class DataFolder<T> {

  private final Identifier folder;
  private final Codec<T> codec;
  private final DataFiles files;
  private volatile Map<Identifier, T> values = Map.of();

  public DataFolder(final Identifier folder, final String name, final Codec<T> codec) {
    this.folder = folder;
    this.codec = codec;
    this.files = new DataFiles(name, LoggerFactory.getLogger(folder.getNamespace())::error);
  }

  public DataFolder<T> register() {
    ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new Listener());
    return this;
  }

  public Map<Identifier, T> all() {
    return values;
  }

  public Optional<T> get(final Identifier id) {
    return Optional.ofNullable(values.get(id));
  }

  public void read(final ResourceManager manager) {
    values = Collections.unmodifiableMap(files.read(manager, folder.getPath(), codec));
  }

  private final class Listener implements SimpleSynchronousResourceReloadListener {

    @Override
    public Identifier getFabricId() {
      return folder;
    }

    @Override
    public void reload(final ResourceManager manager) {
      read(manager);
    }
  }
}
