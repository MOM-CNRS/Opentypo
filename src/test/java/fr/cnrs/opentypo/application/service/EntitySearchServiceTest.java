package fr.cnrs.opentypo.application.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntitySearchServiceTest {

    @Test
    void toPgBigintArrayLiteral_empty() {
        assertEquals("{}", EntitySearchService.toPgBigintArrayLiteral(new long[0]));
        assertEquals("{}", EntitySearchService.toPgBigintArrayLiteral(null));
    }

    @Test
    void toPgBigintArrayLiteral_values() {
        assertEquals("{1,42,99}", EntitySearchService.toPgBigintArrayLiteral(new long[] {1, 42, 99}));
    }
}
