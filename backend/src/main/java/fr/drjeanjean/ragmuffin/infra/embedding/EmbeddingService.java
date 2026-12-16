package fr.drjeanjean.ragmuffin.infra.embedding;

import fr.drjeanjean.ragmuffin.infra.embedding.dto.Embedding;

import java.util.List;

public interface EmbeddingService {

    Embedding embed(String text);

    List<Embedding> embedBatch(List<String> texts);
}
