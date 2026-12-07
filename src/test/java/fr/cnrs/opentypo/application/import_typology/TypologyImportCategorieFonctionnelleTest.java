package fr.cnrs.opentypo.application.import_typology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.cnrs.opentypo.application.dto.ReferenceOpenthesoEnum;
import fr.cnrs.opentypo.domain.entity.EntityType;
import fr.cnrs.opentypo.domain.entity.Langue;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vérifie que {@code description_categorie_fonctionnelle} alimente une liste OpenTheso
 * (comme FONCTION_USAGE) dans le payload SQL d'import Instrumentum.
 */
class TypologyImportCategorieFonctionnelleTest {

    private final TypologyImportRowPayloadBuilder builder = new TypologyImportRowPayloadBuilder();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void instrumentumPayload_includesMultipleCategoriesFonctionnelles() throws Exception {
        Map<String, String> row = new HashMap<>();
        row.put(TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE,
                "Usage domestique:https://opentheso.huma-num.fr/opentheso/?idc=22&idt=t"
                        + "||Outil:https://opentheso.huma-num.fr/opentheso/?idc=23&idt=t");

        Set<String> headers = Set.of(
                TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE);

        EntityType type = new EntityType();
        type.setId(4L);
        Langue fr = new Langue();
        fr.setCode("fr");

        TypologyImportRowPayload payload = builder.build(
                stubOps(),
                1L,
                type,
                "TYP_01",
                null,
                true,
                false,
                null,
                null,
                row,
                headers,
                TypologyImportCollectionProfile.INSTRUMENTUM,
                null,
                new TypologyImportImageUrlCache(),
                fr,
                fr);

        assertNull(payload.getCategorieFonctionnelleRef());
        assertTrue(payload.getReplaceOpenthesoCodes().contains(
                ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name()));
        assertEquals(2, payload.getOpenthesoRefs().stream()
                .filter(r -> ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name().equals(r.getCode()))
                .count());
        assertEquals("Usage domestique", payload.getOpenthesoRefs().stream()
                .filter(r -> ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name().equals(r.getCode()))
                .map(TypologyImportRowPayload.OpenthesoEntry::getValeur)
                .findFirst()
                .orElseThrow());

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(payload));
        assertTrue(json.get("replaceOpenthesoCodes").toString().contains("CATEGORIE_FONCTIONNELLE"));
        long count = 0;
        for (JsonNode ref : json.get("openthesoRefs")) {
            if ("CATEGORIE_FONCTIONNELLE".equals(ref.path("code").asText())) {
                count++;
            }
        }
        assertEquals(2, count);
    }

    @Test
    void ceramiquePayload_ignoresCategorieFonctionnelleColumn() {
        Map<String, String> row = new HashMap<>();
        row.put(TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE,
                "Usage domestique:https://example.org/c||Outil:https://example.org/d");

        Set<String> headers = Set.of(
                TypologyImportInstrumentumConstants.COL_DESCRIPTION_CATEGORIE_FONCTIONNELLE);

        EntityType type = new EntityType();
        type.setId(4L);
        Langue fr = new Langue();
        fr.setCode("fr");

        TypologyImportRowPayload payload = builder.build(
                stubOps(),
                1L,
                type,
                "TYP_01",
                null,
                true,
                false,
                null,
                null,
                row,
                headers,
                TypologyImportCollectionProfile.CERAMIQUE,
                null,
                new TypologyImportImageUrlCache(),
                fr,
                fr);

        assertNull(payload.getCategorieFonctionnelleRef());
        assertTrue(payload.getOpenthesoRefs().stream()
                .noneMatch(r -> ReferenceOpenthesoEnum.CATEGORIE_FONCTIONNELLE.name().equals(r.getCode())));
    }

    private static TypologyImportRowPayloadBuilder.FieldOps stubOps() {
        return new TypologyImportRowPayloadBuilder.FieldOps() {
            @Override
            public boolean columnInCsv(Set<String> csvHeaders, String columnConstant) {
                return csvHeaders.contains(columnConstant.toLowerCase(Locale.ROOT));
            }

            @Override
            public boolean shouldWriteField(Set<String> csvHeaders, String columnConstant,
                                            Map<String, String> row, boolean isCreate) {
                if (!columnInCsv(csvHeaders, columnConstant)) {
                    return false;
                }
                if (isCreate) {
                    return true;
                }
                return org.springframework.util.StringUtils.hasText(getCell(row, columnConstant));
            }

            @Override
            public String getCell(Map<String, String> row, String... keys) {
                for (String key : keys) {
                    String v = row.get(key.toLowerCase(Locale.ROOT));
                    if (v != null && !v.isBlank()) {
                        return v;
                    }
                }
                return "";
            }

            @Override
            public String trimToNull(String s) {
                if (!org.springframework.util.StringUtils.hasText(s)) {
                    return null;
                }
                return s.trim();
            }

            @Override
            public String listToSemicolon(String raw, boolean referencesFormat) {
                return raw;
            }

            @Override
            public String corpusLinksToStorage(String raw) {
                return raw;
            }

            @Override
            public Integer parseIntegerCell(String raw) {
                return null;
            }

            @Override
            public String[] parseLabelUrl(String raw) {
                String t = trimToNull(raw);
                if (t == null) {
                    return new String[]{"", ""};
                }
                if (t.startsWith("http://") || t.startsWith("https://")) {
                    return new String[]{"", t};
                }
                int schemeIdx = t.indexOf("https://");
                if (schemeIdx < 0) {
                    schemeIdx = t.indexOf("http://");
                }
                if (schemeIdx > 0 && t.charAt(schemeIdx - 1) == ':') {
                    return new String[]{t.substring(0, schemeIdx - 1).trim(), t.substring(schemeIdx).trim()};
                }
                int idx = t.indexOf(':');
                if (idx < 0) {
                    return new String[]{t, ""};
                }
                return new String[]{t.substring(0, idx).trim(), t.substring(idx + 1).trim()};
            }

            @Override
            public String[] splitPair(String raw) {
                return parseLabelUrl(raw);
            }

            @Override
            public String firstNonBlank(String first, String second) {
                return org.springframework.util.StringUtils.hasText(first) ? first : second;
            }

            @Override
            public String limitVarcharColumn(String v) {
                return v;
            }

            @Override
            public Optional<TypologyImportRowFieldHelper.ParsedScientificAuthor> parseScientificAuthorToken(String token) {
                return Optional.empty();
            }

            @Override
            public String getAuthorImportRaw(Map<String, String> row) {
                return "";
            }

            @Override
            public boolean columnInCsvScientificAuthors(Set<String> csvHeaders) {
                return false;
            }
        };
    }
}
