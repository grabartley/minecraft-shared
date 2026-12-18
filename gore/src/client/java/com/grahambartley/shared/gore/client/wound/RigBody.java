package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record RigBody(Map<BodyPart, RigPart> parts, List<String> anchors) {

  public static final RigBody NONE = new RigBody(Map.of(), List.of());

  public static final Codec<RigBody> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.unboundedMap(BodyPart.CODEC, RigPart.CODEC)
                          .fieldOf("parts")
                          .forGetter(RigBody::parts),
                      Codec.STRING
                          .listOf()
                          .optionalFieldOf("anchors", List.of())
                          .forGetter(RigBody::anchors))
                  .apply(instance, RigBody::new));

  public RigBody {
    parts = Map.copyOf(parts);
    anchors = List.copyOf(anchors);
  }

  public Optional<RigPart> part(final BodyPart part) {
    return Optional.ofNullable(parts.get(part));
  }

  public Optional<Map.Entry<BodyPart, RigPart>> owner(final String bone) {
    return parts.entrySet().stream().filter(entry -> entry.getValue().names(bone)).findFirst();
  }

  public boolean anchor(final String bone) {
    return anchors.contains(bone);
  }
}
