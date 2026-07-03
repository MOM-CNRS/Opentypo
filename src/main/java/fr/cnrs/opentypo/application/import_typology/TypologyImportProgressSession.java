package fr.cnrs.opentypo.application.import_typology;

import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Progression d'import/analyse partagée entre le thread worker et le poll AJAX.
 * <p>
 * L'import asynchrone utilise une clé de job (UUID) et un index par id de session HTTP
 * pour que le poll lise toujours la même instance JVM que le worker (évite les copies
 * désynchronisées après passivation CDI du bean JSF).
 */
public final class TypologyImportProgressSession {

    public static final String SESSION_ATTRIBUTE = "typologyImportProgress";
    public static final String SESSION_JOB_KEY = "typologyImportProgressJobKey";

    private static final ConcurrentHashMap<String, TypologyImportProgress> REGISTRY = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, TypologyImportProgress> BY_HTTP_SESSION = new ConcurrentHashMap<>();

    private TypologyImportProgressSession() {
    }

    /** Crée une clé de job et enregistre la progression (import asynchrone). */
    public static String registerJob(TypologyImportProgress progress) {
        String key = UUID.randomUUID().toString();
        REGISTRY.put(key, progress);
        return key;
    }

    public static void attachToHttpSession(String httpSessionId, String jobKey, TypologyImportProgress progress) {
        if (jobKey != null && !jobKey.isBlank() && progress != null) {
            REGISTRY.put(jobKey, progress);
        }
        if (httpSessionId != null && !httpSessionId.isBlank() && progress != null) {
            BY_HTTP_SESSION.put(httpSessionId, progress);
        }
    }

    public static TypologyImportProgress forHttpSession(String httpSessionId) {
        if (httpSessionId == null || httpSessionId.isBlank()) {
            return null;
        }
        return BY_HTTP_SESSION.get(httpSessionId);
    }

    public static TypologyImportProgress getJob(String jobKey) {
        if (jobKey == null || jobKey.isBlank()) {
            return null;
        }
        return REGISTRY.get(jobKey);
    }

    public static void publishJob(String jobKey, TypologyImportProgress progress, String httpSessionId) {
        if (jobKey != null && !jobKey.isBlank() && progress != null) {
            REGISTRY.put(jobKey, progress);
        }
        if (httpSessionId != null && !httpSessionId.isBlank() && progress != null) {
            BY_HTTP_SESSION.put(httpSessionId, progress);
        }
    }

    public static void publishJob(String jobKey, TypologyImportProgress progress) {
        publishJob(jobKey, progress, null);
    }

    public static void removeJob(String jobKey, String httpSessionId) {
        if (jobKey != null && !jobKey.isBlank()) {
            REGISTRY.remove(jobKey);
        }
        if (httpSessionId != null && !httpSessionId.isBlank()) {
            BY_HTTP_SESSION.remove(httpSessionId);
        }
    }

    public static void removeJob(String jobKey) {
        removeJob(jobKey, null);
    }

    /** Progression neutre quand un job est actif mais pas encore visible dans le registre. */
    public static TypologyImportProgress emptyProgressForPoll() {
        return emptyProgress();
    }

    /** Analyse synchrone : progression en session HTTP (même thread requête). */
    public static TypologyImportProgress getOrCreate(HttpSession session) {
        if (session == null) {
            return emptyProgress();
        }
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof TypologyImportProgress progress) {
            return progress;
        }
        TypologyImportProgress progress = new TypologyImportProgress();
        session.setAttribute(SESSION_ATTRIBUTE, progress);
        return progress;
    }

    public static TypologyImportProgress fromFacesContext() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return emptyProgress();
        }
        HttpSession session = (HttpSession) fc.getExternalContext().getSession(false);
        if (session != null) {
            TypologyImportProgress live = forHttpSession(session.getId());
            if (live != null) {
                return live;
            }
        }
        return getOrCreate(session);
    }

    public static void bind(HttpSession session, TypologyImportProgress progress) {
        if (session != null && progress != null) {
            session.setAttribute(SESSION_ATTRIBUTE, progress);
        }
    }

    /** @deprecated Préférer {@link #publishJob(String, TypologyImportProgress, String)} pour l'import async. */
    @Deprecated
    public static void publish(HttpSession session, TypologyImportProgress progress) {
        bind(session, progress);
    }

    public static void remove(HttpSession session) {
        if (session != null) {
            session.removeAttribute(SESSION_ATTRIBUTE);
        }
    }

    private static TypologyImportProgress emptyProgress() {
        return new TypologyImportProgress();
    }
}
