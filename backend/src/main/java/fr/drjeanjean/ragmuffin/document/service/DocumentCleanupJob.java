package fr.drjeanjean.ragmuffin.document.service;

import fr.drjeanjean.ragmuffin.document.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DocumentCleanupJob {

    private final DocumentService documentService;
    private final CleanupProperties cleanupProperties;

    @Scheduled(cron = "${app.cleanup.cron}")
    public void cleanupErrorDocuments() {
        log.info("Starting error document cleanup");
        var cutoff = OffsetDateTime.now().minusDays(cleanupProperties.errorRetentionDays());
        var count = documentService.deleteErrorDocumentsModifiedBefore(cutoff);
        if (count > 0) {
            log.info("Cleanup : {} document(s) en erreur supprimés (rétention {} j)", count, cleanupProperties.errorRetentionDays());
        }
    }

    @Scheduled(cron = "${app.cleanup.pending-cron}")
    public void markStalePendingDocumentsAsError() {
        var cutoff = OffsetDateTime.now().minus(cleanupProperties.pendingTimeout());
        var count = documentService.markPendingAsErrorCreatedBefore(cutoff);
        if (count > 0) {
            log.warn("{} document(s) stuck in PENDING for more than {} marked as ERROR",
                    count, cleanupProperties.pendingTimeout());
        }
    }
}
