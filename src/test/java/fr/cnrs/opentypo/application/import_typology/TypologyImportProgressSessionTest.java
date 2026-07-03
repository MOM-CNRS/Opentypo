package fr.cnrs.opentypo.application.import_typology;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TypologyImportProgressSessionTest {

    private String jobKey;

    @AfterEach
    void tearDown() {
        if (jobKey != null) {
            TypologyImportProgressSession.removeJob(jobKey, "test-session-1");
        }
    }

    @Test
    void jobRegistrySharesSameInstanceBetweenWorkerAndPoll() {
        TypologyImportProgress progress = new TypologyImportProgress();
        progress.beginImporting(26);
        jobKey = TypologyImportProgressSession.registerJob(progress);
        String httpSessionId = "test-session-1";
        TypologyImportProgressSession.attachToHttpSession(httpSessionId, jobKey, progress);

        TypologyImportProgress fromWorker = TypologyImportProgressSession.getJob(jobKey);
        assertThat(fromWorker).isSameAs(progress);

        fromWorker.setPreparingImport("Enregistrement en base…");
        fromWorker.tickImportingElement(3, 26, TypologyImportKind.GROUPE, "G1");
        TypologyImportProgressSession.publishJob(jobKey, fromWorker, httpSessionId);

        TypologyImportProgress polled = TypologyImportProgressSession.forHttpSession(httpSessionId);
        assertThat(polled).isSameAs(progress);
        assertThat(polled.getCurrent()).isEqualTo(3);
        assertThat(polled.getTotal()).isEqualTo(26);
        assertThat(polled.getDetailMessage()).isEqualTo("Groupe « G1 »");
    }
}
