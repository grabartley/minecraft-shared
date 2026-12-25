package com.grahambartley.shared.journal.given;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.journal.TestJournals;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GivenAdoptionsTest {

  @Test
  @DisplayName("saved names become the ids of their journals and unknown names are dropped")
  void books() {
    final GivenAdoptions.Adoption adoption =
        new GivenAdoptions.Adoption(null, Map.of("notes", TestJournals.NOTEBOOK));
    assertEquals(Set.of(TestJournals.NOTEBOOK.id()), adoption.books(List.of("notes", "long_gone")));
    assertEquals(Set.of(), adoption.books(List.of()));
  }
}
