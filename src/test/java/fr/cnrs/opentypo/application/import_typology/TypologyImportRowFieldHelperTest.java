package fr.cnrs.opentypo.application.import_typology;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TypologyImportRowFieldHelperTest {

    @Test
    void listToSemicolon_joinsValues() {
        assertEquals("a;b", TypologyImportRowFieldHelper.listToSemicolon("a||b", false));
    }

    @Test
    void parseIntegerCell_parsesOrNull() {
        assertEquals(42, TypologyImportRowFieldHelper.parseIntegerCell("42"));
        assertNull(TypologyImportRowFieldHelper.parseIntegerCell(""));
    }
}
