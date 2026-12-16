package fr.drjeanjean.ragmuffin.document.jms;

import fr.drjeanjean.ragmuffin.document.DocumentService;
import fr.drjeanjean.ragmuffin.document.service.tool.ChunkingService;
import fr.drjeanjean.ragmuffin.document.service.tool.FileStorageService;
import fr.drjeanjean.ragmuffin.infra.tika.TikaService;
import fr.drjeanjean.ragmuffin.infra.embedding.EmbeddingService;
import fr.drjeanjean.ragmuffin.infra.qdrant.QdrantService;
import fr.drjeanjean.ragmuffin.infra.qdrant.dto.Chunk;
import fr.drjeanjean.ragmuffin.workspace.WorkspaceService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DocumentIngestionJmsListener {

    private final TikaService tikaService;
    private final ChunkingService chunkingService;
    private final FileStorageService fileStorageService;
    private final EmbeddingService embeddingService;
    private final QdrantService qdrantService;
    private final WorkspaceService workspaceService;
    private final DocumentService documentService;
    private final JsonMapper jsonMapper;

    @JmsListener(destination = "document-ingestion")
    @SneakyThrows
    public void onMessage(String json) {
        var message = jsonMapper.readValue(json, IngestionJmsMessage.class);
        var documentId = message.documentId();
        var workspaceId = message.workspaceId();
        var fileName = message.fileName();
        log.info("Starting ingestion for document {} ({})", documentId, fileName);

        var filePath = fileStorageService.resolvePath(workspaceId, documentId, message.extension());

        var workspace = workspaceService.findById(workspaceId);

        var text = tikaService.extract(filePath);
        if (text.isEmpty()) {
            log.error("No text extracted from document {} ({}): empty document, or OCR found no text", documentId, fileName);
            documentService.markError(documentId);
            return; // Pas d'exception : réessayer ne changerait rien, le broker ne doit pas rejouer le message
        }
        log.info("Document {} : {} characters extracted from {}", documentId, text.length(), fileName);

        var chunkTexts = chunkingService.chunk(text, workspace.getChunkSize(), workspace.getChunkOverlap());
        if (chunkTexts.isEmpty()) {
            log.error("No chunks generated from document {} ({})", documentId, fileName);
            documentService.markError(documentId);
            return;
        }
        log.info("Document {} : split into {} chunks", documentId, chunkTexts.size());

        var embeddings = embeddingService.embedBatch(chunkTexts);
        log.info("Document {} : {} dense + sparse embeddings computed", documentId, embeddings.size());

        var chunks = toChunks(chunkTexts, workspaceId, documentId, fileName);
        qdrantService.store(chunks, embeddings);
        log.info("Document {} : {} embedded chunks stored in Qdrant", documentId, chunks.size());

        if (documentService.markIndexed(documentId, chunks.size())) {
            log.info("Document {} indexed successfully", documentId);
        } else {
            log.warn("Document {} no longer exists: removing its vectors", documentId);
            qdrantService.deleteByDocumentId(documentId);
        }
    }

    @JmsListener(destination = "DLQ", selector = "_AMQ_ORIG_ADDRESS = 'document-ingestion'")
    @SneakyThrows
    public void onDlq(String json) {
        var message = jsonMapper.readValue(json, IngestionJmsMessage.class);
        log.error("Ingestion definitively failed for document {} after all retries", message.documentId());
        qdrantService.deleteByDocumentId(message.documentId());
        documentService.markError(message.documentId());
    }

    private ArrayList<Chunk> toChunks(List<String> chunkTexts, UUID workspaceId, UUID documentId, String fileName) {
        var chunks = new ArrayList<Chunk>(chunkTexts.size());
        var i = 0;
        for (var chunkText : chunkTexts) {
            chunks.add(new Chunk(chunkText, workspaceId, documentId, fileName, i));
            i++;
        }
        return chunks;
    }
}
