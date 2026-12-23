package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillModifier;
import com.grahambartley.shared.skills.api.SkillNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

public final class RankLines {

  private static final double PERCENT = 100.0;

  private RankLines() {}

  public static List<Text> of(final Skill skill, final int rank) {
    final List<Text> lines = new ArrayList<>();
    skill
        .rank(rank)
        .ifPresent(
            held -> {
              held.attributes().stream()
                  .filter(modifier -> modifier.amount() != 0.0)
                  .map(RankLines::attribute)
                  .forEach(lines::add);
              held.values().entrySet().stream()
                  .sorted(Map.Entry.comparingByKey())
                  .filter(
                      value ->
                          Language.getInstance()
                              .hasTranslation(SkillNames.valueKey(value.getKey())))
                  .map(value -> value(value.getKey(), value.getValue()))
                  .forEach(lines::add);
            });
    return lines;
  }

  static Text attribute(final SkillModifier modifier) {
    final EntityAttributeModifier.Operation operation = modifier.operation();
    final double shown =
        operation == EntityAttributeModifier.Operation.ADD_VALUE
            ? modifier.amount()
            : modifier.amount() * PERCENT;
    return Text.translatable(
        "attribute.modifier." + (shown > 0.0 ? "plus." : "take.") + operation.getId(),
        number(Math.abs(shown)),
        Text.translatable(modifier.attribute().value().getTranslationKey()));
  }

  static Text value(final Identifier value, final double amount) {
    return Text.translatable(SkillNames.valueKey(value), number(amount), number(amount * PERCENT));
  }

  static String number(final double amount) {
    return AttributeModifiersComponent.DECIMAL_FORMAT.format(amount);
  }
}
