package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.body.LimbCondition;
import java.util.Arrays;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public final class NewCuts {

  static final long FRESH_TICKS = 10L;

  private NewCuts() {}

  public static List<BodyPart> of(
      @Nullable final BodyState before, final BodyState now, final long time) {
    return Arrays.stream(BodyPart.values())
        .filter(now::missing)
        .filter(
            part ->
                before == null
                    ? time - now.parts().get(part).lostAt() <= FRESH_TICKS
                    : before.condition(part) == LimbCondition.WHOLE)
        .toList();
  }
}
