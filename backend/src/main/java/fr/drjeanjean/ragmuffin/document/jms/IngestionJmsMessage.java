package fr.drjeanjean.ragmuffin.document.jms;

import java.util.UUID;

public record IngestionJmsMessage(UUID documentId, UUID workspaceId, String fileName, String extension) {
}
