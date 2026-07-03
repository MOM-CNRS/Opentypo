package fr.cnrs.opentypo.application.import_typology;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Utilitaires de transformation des cellules CSV pour {@link TypologyImportRowPayloadBuilder}.
 */
final class TypologyImportRowFieldHelper {

    private static final Pattern LIST_SPLIT = Pattern.compile(TypologyImportConstants.LIST_SEPARATOR);

    private TypologyImportRowFieldHelper() {
    }

    record ParsedScientificAuthor(String prenom, String nom) {
    }

    static boolean columnInCsvScientificAuthors(Set<String> csvHeaders) {
        return columnInCsv(csvHeaders, TypologyImportConstants.COL_AUTEUR_SCIENTIFIQUE)
                || columnInCsv(csvHeaders, TypologyImportConstants.COL_AUTEURS_SCIENTIFIQUES);
    }

    static String getAuthorImportRaw(Map<String, String> row) {
        return getCell(row, TypologyImportConstants.COL_AUTEUR_SCIENTIFIQUE, TypologyImportConstants.COL_AUTEURS_SCIENTIFIQUES);
    }

    static Optional<ParsedScientificAuthor> parseScientificAuthorToken(String token) {
        String t = token.trim();
        if (!StringUtils.hasText(t)) {
            return Optional.empty();
        }
        if (t.startsWith("{") && t.endsWith("}")) {
            t = t.substring(1, t.length() - 1).trim();
        }
        int comma = t.indexOf(',');
        if (comma > 0 && comma < t.length() - 1) {
            String prenom = t.substring(0, comma).trim();
            String nom = t.substring(comma + 1).trim();
            if (StringUtils.hasText(prenom) && StringUtils.hasText(nom)) {
                return Optional.of(new ParsedScientificAuthor(prenom, nom));
            }
        }
        if (!t.contains(",") && t.contains(":")) {
            String[] pair = splitPair(t);
            String left = trimToNull(pair[0]);
            String right = trimToNull(pair[1]);
            if (left != null && right != null) {
                return Optional.of(new ParsedScientificAuthor(right, left));
            }
        }
        return Optional.empty();
    }

    static String corpusLinksToStorage(String raw) {
        String t = trimToNull(raw);
        if (!StringUtils.hasText(t)) {
            return null;
        }
        String normalized = t.replace("##", "||");
        String[] parts = LIST_SPLIT.split(normalized);
        ArrayList<String> unique = new ArrayList<>();
        for (String part : parts) {
            if (!StringUtils.hasText(part)) {
                continue;
            }
            String entry = part.trim();
            if (!StringUtils.hasText(entry)) {
                continue;
            }
            String[] pair = entry.split("\\|", 2);
            if (pair.length < 2) {
                continue;
            }
            String label = pair[0] != null ? pair[0].trim() : "";
            String url = pair[1] != null ? pair[1].trim() : "";
            if (!StringUtils.hasText(label) || !StringUtils.hasText(url)) {
                continue;
            }
            boolean dup = unique.stream().anyMatch(u -> {
                String[] up = u.split("\\|", 2);
                if (up.length < 2) {
                    return false;
                }
                return up[0].trim().equalsIgnoreCase(label) && up[1].trim().equalsIgnoreCase(url);
            });
            if (!dup) {
                unique.add(label.replace("|", " ").replace(";", " ").trim() + "|"
                        + url.replace("|", "%7C").replace(";", "%3B").trim());
            }
        }
        if (unique.isEmpty()) {
            return null;
        }
        return String.join("; ", unique);
    }

    static String listToSemicolon(String raw, boolean referencesFormat) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String normalized = raw.replace("##", "||");
        String[] parts = LIST_SPLIT.split(normalized);
        ArrayList<String> trimmed = new ArrayList<>();
        for (String part : parts) {
            String t = part.trim();
            if (!StringUtils.hasText(t)) {
                continue;
            }
            if (referencesFormat) {
                String[] pair = splitPair(t);
                t = pair[0];
            } else if (t.contains(":")) {
                t = String.join(";", splitColonValues(t));
            }
            if (StringUtils.hasText(t)) {
                trimmed.add(t);
            }
        }
        if (trimmed.isEmpty()) {
            return null;
        }
        return String.join(";", trimmed);
    }

    static Integer parseIntegerCell(String raw) {
        String t = trimToNull(raw);
        if (t == null) {
            return null;
        }
        return Integer.parseInt(t.trim());
    }

    private static boolean columnInCsv(Set<String> csvHeaders, String columnConstant) {
        return csvHeaders.contains(columnConstant.toLowerCase(Locale.ROOT));
    }

    private static String getCell(Map<String, String> row, String... keys) {
        if (row == null || keys == null) {
            return "";
        }
        for (String key : keys) {
            if (!StringUtils.hasText(key)) {
                continue;
            }
            String v = row.get(key.toLowerCase(Locale.ROOT));
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }

    private static String trimToNull(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String[] splitPair(String raw) {
        if (!StringUtils.hasText(raw)) {
            return new String[]{"", ""};
        }
        String v = raw.trim();
        int idx = v.indexOf(':');
        if (idx < 0) {
            return new String[]{v, ""};
        }
        return new String[]{v.substring(0, idx).trim(), v.substring(idx + 1).trim()};
    }

    private static String[] splitColonValues(String raw) {
        String[] vals = raw.split(":");
        ArrayList<String> cleaned = new ArrayList<>();
        for (String v : vals) {
            String t = v.trim();
            if (StringUtils.hasText(t)) {
                cleaned.add(t);
            }
        }
        return cleaned.toArray(new String[0]);
    }
}
